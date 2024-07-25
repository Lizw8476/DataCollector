package com.streamsets.pipeline.stage.origin;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.PostgresEncryption;
import com.streamsets.pipeline.lib.jdbc.PostgresqlErrors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.DecoderValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.Groups;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PgVersionValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresCDCConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresWalRecordTransformer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PollingPolicy;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresCDCExtendedRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresSQLCDCOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordBuilderMapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordContentsValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.Wal2JsonFormatValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecordFilter;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.postgresql.PGProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.replication.LogSequenceNumber;

public class AuroraPostgresCDCSource extends BaseSource implements OffsetCommitter, PostgresSQLCDCOrigin {
   private static final Logger LOG = LoggerFactory.getLogger(AuroraPostgresCDCSource.class);
   private static final String DRIVER_CLASSNAME = "hikariConfigBean.driverClassName";
   private static final String CONNECTION_STR = "hikariConfigBean.connectionString";
   private static final String REPLICATION_SLOT_CONFIG = "auroraPostgresCDCConfigBean.slot";
   private static final String DUMMY_RETURN = "dummy-not-used";
   private static final String DATE_FORMAT_PATTERN = "MM-dd-yyyy HH:mm:ss";
   private final PostgresCDCConfigBean configBean;
   private final PostgresEncryption hikariConfigBean;
   private Connection connection = null;
   private AuroraPostgresCDCWalReceiver walReceiver = null;
   private BlockingQueue cdcQueue;
   private Map cdcMetrics;
   private SafeScheduledExecutorService cdcExecutor;
   private Future cdcGeneratorFuture;
   private ErrorRecordHandler errorRecordHandler;
   private PostgresWalRecordTransformer postgresWalRecordTransformer;
   private PrimaryKeyWarehouse primaryKeyWarehouse;
   private final Properties properties;
   private PollingPolicy pooling;
   private String configInitialOffset;
   private LocalDateTime startDate;
   private ZoneId zoneId;

   public AuroraPostgresCDCSource(PostgresEncryption hikariConfigBean, PostgresCDCConfigBean postgresCDCConfigBean) {
      this.pooling = PollingPolicy.MS_0001;
      this.configInitialOffset = null;
      this.configBean = postgresCDCConfigBean;
      this.hikariConfigBean = hikariConfigBean;
      this.properties = new Properties();
      PGProperty.USER.set(this.properties, this.hikariConfigBean.getUsername().get());
      PGProperty.PASSWORD.set(this.properties, this.hikariConfigBean.getPassword().get());
      this.properties.putAll(hikariConfigBean.getDriverProperties());
   }

   public ZoneId getZoneId() {
      return this.zoneId;
   }

   public LocalDateTime getStartDate() {
      return this.startDate;
   }

   public PostgresCDCConfigBean getConfigBean() {
      return this.configBean;
   }

   public String getConfigInitialOffset() {
      return this.configInitialOffset;
   }

   private void setConfigInitialOffset(String configInitialOffset) {
      this.configInitialOffset = configInitialOffset;
   }

   public List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      if ((this.configBean.wal2jsonFormat == Wal2JsonFormatValues.CHUNKED_TRANSACTION || this.configBean.wal2jsonFormat == Wal2JsonFormatValues.OPERATION) && this.configBean.recordContents == RecordContentsValues.TRANSACTION) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("CDC", "configBean.wal2jsonFormat", PostgresqlErrors.POSTGRES_INIT_03, new Object[]{this.configBean.wal2jsonFormat}));
         return issues;
      } else {
         if (this.configBean.recordContents == RecordContentsValues.OPERATION && (this.configBean.wal2jsonFormat == Wal2JsonFormatValues.TRANSACTION || this.configBean.wal2jsonFormat == Wal2JsonFormatValues.CHUNKED_TRANSACTION)) {
            LOG.warn(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_04, new Object[0]));
         }

         if (!this.hikariConfigBean.driverClassName.isEmpty()) {
            try {
               Class.forName(this.hikariConfigBean.driverClassName);
            } catch (ClassNotFoundException var9) {
               LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_03, var9, new Object[]{this.hikariConfigBean.driverClassName, var9.getMessage()}));
               issues.add(((Source.Context)this.getContext()).createConfigIssue("Aurora PostgreSQL CDC", "hikariConfigBean.driverClassName", JdbcInitErrors.JDBC_INIT_03, new Object[]{this.hikariConfigBean.driverClassName, var9.toString()}));
            }
         }

         issues.addAll(this.hikariConfigBean.validateConfigs(this.getContext()));
         Optional var10000 = this.validatePostgresCDCConfigBean(this.configBean);
         Objects.requireNonNull(issues);
         var10000.ifPresent(issues::addAll);

         try {
            this.connection = this.hikariConfigBean.getConnection(this.hikariConfigBean.getConnectionString(), this.properties);
         } catch (StageException var8) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", var8.getErrorCode(), var8.getParams()));
         }

         if (issues.isEmpty()) {
            this.primaryKeyWarehouse = new PrimaryKeyWarehouse(this.connection);
            RecordsBuilder recordBuilder = RecordBuilderMapper.newBuilder(this.configBean.wal2jsonFormat, this.configBean.recordContents, (Source.Context)this.getContext(), new WalRecordFilter(this.getConfigBean(), this, (record, changes) -> {
               return new AuroraPostgresWalRecord((AuroraPostgresWalRecord)record, changes);
            }), this.postgresWalRecordTransformer, this.primaryKeyWarehouse);
            if (recordBuilder == null) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue("CDC", "wal2jsonFormat", PostgresqlErrors.POSTGRES_INIT_04, new Object[]{this.configBean.wal2jsonFormat, this.configBean.recordContents}));
            }

            String info;
            try {
               try {
                  this.walReceiver = new AuroraPostgresCDCWalReceiver(this.configBean, this.hikariConfigBean, this.getContext(), recordBuilder);
               } catch (StageException var7) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", var7.getErrorCode(), var7.getParams()));
               }

               if (!this.configBean.baseConfigBean.schemaTableConfigs.isEmpty()) {
                  var10000 = this.walReceiver.validateSchemaAndTables();
                  Objects.requireNonNull(issues);
                  var10000.ifPresent(issues::addAll);
               }

               try {
                  LogSequenceNumber lsn = this.walReceiver.createReplicationStream(this.getConfigInitialOffset());
                  LOG.debug("WAL Receiver will start reading from '{}'", lsn.asString());
               } catch (StageException var6) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "auroraPostgresCDCConfigBean.slot", var6.getErrorCode(), var6.getParams()));
               }
            } catch (SQLException var10) {
               ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var10);
               info = ErrorInformationRetriever.retrieveErrorCause(var10);
               LOG.error(ErrorLogFormatter.formatException(errorCode, var10, new Object[]{info}));
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", errorCode, new Object[]{info}));
            } catch (TimeoutException | InterruptedException var11) {
               LOG.error("Error while connecting to DB", var11);
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", JdbcErrors.JDBC_00, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var11)}));
            } catch (Exception var12) {
               Throwable cause = var12.getCause();
               info = cause != null ? var12.getMessage() + " - " + cause.getMessage() : var12.getMessage();
               LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_INIT_09, var12, new Object[]{info}));
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "", PostgresqlErrors.POSTGRES_INIT_09, new Object[]{info, var12}));
            }
         }

         if (issues.isEmpty()) {
            this.cdcQueue = new LinkedBlockingQueue(this.configBean.generatorQueueMaxSize);
            this.cdcExecutor = new SafeScheduledExecutorService(1, "Postgres CDC Generator");
            this.cdcGeneratorFuture = this.cdcExecutor.schedule(this.getCdcReadRunnable(), 1L, TimeUnit.SECONDS);
            this.cdcMetrics = (Map)((Source.Context)this.getContext()).createGauge("CDC Metrics").getValue();
            this.updateCDCMetrics();
         }

         return issues;
      }
   }

   private boolean isBatchDone(int currentBatchSize, int maxBatchSize, long startTime) {
      return ((Source.Context)this.getContext()).isStopped() || currentBatchSize >= maxBatchSize || System.currentTimeMillis() - startTime >= this.configBean.maxBatchWaitTime;
   }

   public void savepoint(PostgresCDCExtendedRecord extendedRecord) {
      if (extendedRecord != null && extendedRecord.getNextLogSequenceNumber() != null) {
         this.getWalReceiver().setNextLSN(new AuroraPostgresLogSequenceNumberWrapper(LogSequenceNumber.valueOf(extendedRecord.getNextLogSequenceNumber())));
      }

   }

   public void commit(String offset) throws StageException {
      this.walReceiver.commitCurrentOffset();
   }

   private Runnable getCdcReadRunnable() {
      return () -> {
         label54:
         while(true) {
            try {
               if (!((Source.Context)this.getContext()).isStopped()) {
                  List recordList = this.getWalReceiver().read();
                  if (recordList != null) {
                     this.pooling = PollingPolicy.MS_0001;
                     Iterator var2 = recordList.iterator();

                     while(true) {
                        if (!var2.hasNext()) {
                           continue label54;
                        }

                        PostgresCDCExtendedRecord record = (PostgresCDCExtendedRecord)var2.next();
                        this.cdcQueue.put(record);
                        this.updateCDCMetrics();
                     }
                  }

                  if (this.configBean.pollInterval <= 0) {
                     continue;
                  }

                  if (this.configBean.recordContents != RecordContentsValues.OPERATION || this.configBean.wal2jsonFormat != Wal2JsonFormatValues.OPERATION && this.configBean.wal2jsonFormat != Wal2JsonFormatValues.CHUNKED_TRANSACTION) {
                     Thread.sleep((long)this.configBean.pollInterval);
                  } else if (this.pooling != null && this.pooling.next() != null) {
                     Thread.sleep(this.pooling.time());
                  } else {
                     Thread.sleep((long)this.configBean.pollInterval);
                  }

                  if (this.pooling != null) {
                     this.pooling = this.pooling.next();
                  }
                  continue;
               }
            } catch (InterruptedException var4) {
               LOG.warn("Interrupted generator thread during polling");
            } catch (Exception var5) {
               LOG.error("Error from CDC generator", var5);
               throw new RuntimeException(var5);
            }

            return;
         }
      };
   }

   private void updateCDCMetrics() {
      this.cdcMetrics.put("Queue Size", this.cdcQueue.size());
      this.cdcMetrics.put("Queue Capacity", this.cdcQueue.remainingCapacity());
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      maxBatchSize = Math.min(this.configBean.baseConfigBean.maxBatchSize, maxBatchSize);
      int currentBatchSize = 0;
      long startTime = System.currentTimeMillis();

      while(!this.isBatchDone(currentBatchSize, maxBatchSize, startTime)) {
         if (!this.walReceiver.isWalSenderActive()) {
            LOG.error(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_07, new Object[0]));
            throw new StageException(PostgresqlErrors.POSTGRES_07, new Object[0]);
         }

         if (this.cdcGeneratorFuture.isDone()) {
            try {
               this.cdcGeneratorFuture.get();
               return lastSourceOffset;
            } catch (Exception var13) {
               String info = ErrorInformationRetriever.retrieveErrorCause(var13);
               LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_08, var13, new Object[]{info}));
               throw new StageException(PostgresqlErrors.POSTGRES_08, new Object[]{info, var13});
            }
         }

         long timeElapsed = System.currentTimeMillis() - startTime;
         long waitTimeMillis = Math.max(1000L, this.configBean.maxBatchWaitTime - timeElapsed);

         PostgresCDCExtendedRecord extendedRecord;
         try {
            if (this.configBean.pollInterval > 0) {
               extendedRecord = (PostgresCDCExtendedRecord)this.cdcQueue.poll((long)this.configBean.pollInterval, TimeUnit.MILLISECONDS);
            } else {
               extendedRecord = (PostgresCDCExtendedRecord)this.cdcQueue.poll(1000L, TimeUnit.MILLISECONDS);
            }
         } catch (InterruptedException var15) {
            LOG.warn("Interrupted during cdc queue poll");
            Thread.currentThread().interrupt();
            return lastSourceOffset;
         }

         if (extendedRecord == null) {
            LOG.trace("Received null WAL record");
         } else {
            this.updateCDCMetrics();

            try {
               String recordLsn = ((AuroraPostgresLogSequenceNumberWrapper)extendedRecord.getLogSequenceNumber()).getAsString();
               LOG.debug("Received CDC with LSN {} from stream value", recordLsn);
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Valid CDC: {} ", extendedRecord);
               }

               if (extendedRecord.getRecord() != null) {
                  batchMaker.addRecord(extendedRecord.getRecord(), new String[0]);
                  ++currentBatchSize;
               }

               this.savepoint(extendedRecord);
               this.updateCDCMetrics();
            } catch (OnRecordErrorException var14) {
               this.errorRecordHandler.onError(var14);
            }
         }
      }

      return "dummy-not-used";
   }

   private Optional validatePostgresCDCConfigBean(PostgresCDCConfigBean configBean) {
      List issues = new ArrayList();
      if (configBean.minVersion == null) {
         this.configBean.minVersion = PgVersionValues.NINEFOUR;
      }

      if (configBean.decoderValue == null) {
         this.configBean.decoderValue = DecoderValues.WAL2JSON;
      }

      if (configBean.replicationType == null) {
         this.configBean.replicationType = "database";
      }

      if ((long)configBean.pollInterval > configBean.maxBatchWaitTime) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.pollInterval", PostgresqlErrors.POSTGRES_INIT_08, new Object[]{configBean.pollInterval, configBean.maxBatchWaitTime}));
      }

      if (configBean.parseDateTime) {
         ZoneId parseZoneId = ZoneId.of(configBean.dbTimeZone);
         this.postgresWalRecordTransformer = new PostgresWalRecordTransformer(parseZoneId);
      }

      switch (configBean.startValue) {
         case LSN:
            if (configBean.startLSN != null && !configBean.startLSN.isEmpty() && !LogSequenceNumber.valueOf(configBean.startLSN).equals(LogSequenceNumber.INVALID_LSN)) {
               this.setConfigInitialOffset(configBean.startLSN);
            } else {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.startLSN", PostgresqlErrors.POSTGRES_INIT_05, new Object[0]));
            }
            break;
         case DATE:
            this.zoneId = ZoneId.of(configBean.dbTimeZone);

            try {
               this.startDate = LocalDateTime.parse(configBean.startDate, DateTimeFormatter.ofPattern("MM-dd-yyyy HH:mm:ss"));
               this.setConfigInitialOffset(LogSequenceNumber.valueOf(1L).asString());
            } catch (DateTimeParseException var4) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.startDate", PostgresqlErrors.POSTGRES_INIT_06, new Object[]{var4.getMessage()}));
            }
            break;
         case LATEST:
            this.setConfigInitialOffset(null);
            break;
         default:
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.startValue", PostgresqlErrors.POSTGRES_INIT_07, new Object[0]));
      }

      return Optional.of(issues);
   }

   public AuroraPostgresCDCWalReceiver getWalReceiver() {
      return this.walReceiver;
   }

   public void destroy() {
      if (this.cdcGeneratorFuture != null) {
         this.cdcGeneratorFuture.cancel(true);
      }

      if (this.cdcExecutor != null) {
         this.cdcExecutor.shutdown();

         try {
            this.cdcExecutor.awaitTermination(5L, TimeUnit.MINUTES);
         } catch (InterruptedException var5) {
            LOG.warn("Interrupted when waiting for CDC Executor to finish");
            Thread.currentThread().interrupt();
         }
      }

      if (this.getWalReceiver() != null) {
         if (this.configBean.removeSlotOnClose) {
            try {
               this.getWalReceiver().dropReplicationSlot(this.configBean.slot);
            } catch (StageException var4) {
               LOG.error(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_05, new Object[]{this.configBean.slot}));
            }
         }

         try {
            this.getWalReceiver().close();
         } catch (SQLException var3) {
            LOG.error("Error while closing connection: {}", var3.getMessage(), var3);
         }
      }

      if (this.connection != null) {
         try {
            this.connection.close();
         } catch (SQLException var2) {
            LOG.warn("Error closing thr database connection when stopping the pipeline", var2);
         }
      }

   }
}
