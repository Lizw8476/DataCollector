package com.streamsets.pipeline.stage.origin;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.PostgresEncryption;
import com.streamsets.pipeline.lib.jdbc.PostgresqlErrors;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.SchemaAndTable;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.SchemaTableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.DecoderValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.Groups;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresCDCConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresCDCConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalReceiver;
import java.nio.ByteBuffer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.PGConnection;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.PGProperty;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.replication.LogSequenceNumber;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.replication.PGReplicationStream;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.replication.fluent.logical.ChainedLogicalStreamBuilder;

public class AuroraPostgresCDCWalReceiver implements WalReceiver {
   private static final Logger LOG = LoggerFactory.getLogger(AuroraPostgresCDCWalReceiver.class);
   private static final String SCHEMA_AND_TABLE_CONFIG_PATH = "postgresCDCConfigBean.baseConfigBean.schemaTableConfigs";
   private final Properties cdcProperties;
   private final Properties dmlProperties;
   private final String uri;
   private final Stage.Context context;
   private final String slotName;
   private final DecoderValues outputPlugin;
   private String configuredPlugin;
   private Boolean slotActive;
   private String restartLsn;
   private String confirmedFlushLSN;
   private Connection connection;
   private PGReplicationStream stream;
   private List schemasAndTables;
   @VisibleForTesting
   PostgresCDCConfigBean configBean;
   private final HikariPoolConfigBean hikariConfigBean;
   private final RecordsBuilder recordsBuilder;
   private final String applicationName;
   private final AtomicBoolean isWalSenderActive = new AtomicBoolean(true);
   private volatile AuroraPostgresLogSequenceNumberWrapper nextLSN;
   private final Object sendUpdatesMutex = new Object();
   private final SafeScheduledExecutorService pgWalStatusMgrExecutor = new SafeScheduledExecutorService(2, "Postgres Wal Status Manager");
   private final JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();
   private final long statusInterval;
   private final Map walSenderStatusGauge;

   public AuroraPostgresCDCWalReceiver(PostgresCDCConfigBean configBean, PostgresEncryption hikariConfigBean, Stage.Context context, RecordsBuilder recordsBuilder) throws StageException {
      this.configBean = configBean;
      this.hikariConfigBean = hikariConfigBean;
      this.recordsBuilder = recordsBuilder;
      this.context = context;
      this.statusInterval = TimeUnit.SECONDS.toMillis((long)configBean.statusInterval);
      this.dmlProperties = new Properties();
      this.dmlProperties.putAll(hikariConfigBean.getDriverProperties());
      PGProperty.USER.set(this.dmlProperties, hikariConfigBean.getUsername().get());
      PGProperty.PASSWORD.set(this.dmlProperties, hikariConfigBean.getPassword().get());
      this.connection = hikariConfigBean.getConnection(hikariConfigBean.getConnectionString(), this.dmlProperties);
      this.checkCDCIsEnabled();
      this.slotName = configBean.slot;
      this.outputPlugin = configBean.decoderValue;
      this.uri = hikariConfigBean.getConnectionString();
      this.configuredPlugin = null;
      this.slotActive = false;
      this.restartLsn = null;
      this.confirmedFlushLSN = null;
      this.applicationName = UUID.randomUUID().toString();
      this.walSenderStatusGauge = (Map)context.createGauge("Wal Sender Status").getValue();
      this.cdcProperties = new Properties();
      this.cdcProperties.putAll(hikariConfigBean.getDriverProperties());
      PGProperty.USER.set(this.cdcProperties, hikariConfigBean.getUsername().get());
      PGProperty.PASSWORD.set(this.cdcProperties, hikariConfigBean.getPassword().get());
      PGProperty.ASSUME_MIN_SERVER_VERSION.set(this.cdcProperties, configBean.minVersion.getLabel());
      PGProperty.REPLICATION.set(this.cdcProperties, configBean.replicationType);
      PGProperty.PREFER_QUERY_MODE.set(this.cdcProperties, "simple");
      PGProperty.APPLICATION_NAME.set(this.cdcProperties, this.applicationName);
   }

   public Optional validateSchemaAndTables() {
      List issues = new ArrayList();
      this.schemasAndTables = new ArrayList();
      Iterator var2 = this.getSchemaAndTableConfig().iterator();

      while(var2.hasNext()) {
         SchemaTableConfigBean tables = (SchemaTableConfigBean)var2.next();
         Optional var10000 = this.validateSchemaAndTable(tables);
         Objects.requireNonNull(issues);
         var10000.ifPresent(issues::add);
      }

      if (this.isThereAFilter() && this.schemasAndTables.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_04, new Object[0]));
         issues.add(this.getContext().createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.baseConfigBean.schemaTableConfigs", JdbcInitErrors.JDBC_INIT_04, new Object[0]));
      }

      return Optional.of(issues);
   }

   List getSchemaAndTableConfig() {
      return this.configBean.baseConfigBean.schemaTableConfigs;
   }

   private void checkCDCIsEnabled() {
      try {
         PreparedStatement preparedStatement = this.connection.prepareStatement("SHOW wal_level");

         try {
            ResultSet rs = preparedStatement.executeQuery();

            try {
               if (rs.next()) {
                  String walLevel = rs.getString(1);
                  if (!walLevel.equals("logical")) {
                     throw new StageException(PostgresqlErrors.POSTGRES_15, new Object[]{walLevel});
                  }
               } else {
                  LOG.warn("Unable to retrieve the WAL level to ensure CDC is active.No data was retrieved after querying the database.");
               }
            } catch (Throwable var7) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var8) {
            if (preparedStatement != null) {
               try {
                  preparedStatement.close();
               } catch (Throwable var5) {
                  var8.addSuppressed(var5);
               }
            }

            throw var8;
         }

         if (preparedStatement != null) {
            preparedStatement.close();
         }
      } catch (SQLException var9) {
         LOG.warn("Unable to execute the query to retrieve the WAL level to ensure CDC is active.");
      }

   }

   private boolean isThereAFilter() {
      boolean filterExist = false;

      SchemaTableConfigBean tables;
      for(Iterator it = this.getSchemaAndTableConfig().iterator(); !filterExist && it.hasNext(); filterExist = !tables.schema.isEmpty() || !tables.table.isEmpty()) {
         tables = (SchemaTableConfigBean)it.next();
      }

      return filterExist;
   }

   private Optional validateSchemaAndTable(SchemaTableConfigBean tables) {
      Stage.ConfigIssue issue = null;
      if (tables.schema.isEmpty() && tables.table.isEmpty()) {
         return Optional.empty();
      } else {
         Pattern pattern = null;

         try {
            pattern = StringUtils.isEmpty(tables.excludePattern) ? null : Pattern.compile(tables.excludePattern);
         } catch (IllegalArgumentException var8) {
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_51, new Object[]{tables.excludePattern, var8.getMessage()}));
            issue = this.getContext().createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.baseConfigBean.schemaTableConfigs", JdbcInitErrors.JDBC_INIT_51, new Object[]{tables.excludePattern, var8.getMessage()});
            return Optional.ofNullable(issue);
         }

         String schemaName;
         try {
            ResultSet rs = this.getJdbcUtil().getTableAndViewMetadata(this.connection, tables.schema, tables.table);

            try {
               label55:
               while(true) {
                  String tableName;
                  do {
                     if (!rs.next()) {
                        break label55;
                     }

                     schemaName = rs.getString("table_schem");
                     tableName = rs.getString("table_name");
                  } while(pattern != null && pattern.matcher(tableName).matches());

                  schemaName = schemaName.trim();
                  tableName = tableName.trim();
                  this.schemasAndTables.add(new SchemaAndTable(schemaName, tableName));
               }
            } catch (Throwable var9) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var7) {
                     var9.addSuppressed(var7);
                  }
               }

               throw var9;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (SQLException var10) {
            schemaName = ErrorInformationRetriever.retrieveErrorCause(var10);
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_210, var10, new Object[]{tables.table, schemaName}));
            issue = this.getContext().createConfigIssue(Groups.CDC.name(), "postgresCDCConfigBean.baseConfigBean.schemaTableConfigs", JdbcErrors.JDBC_210, new Object[]{tables.table, schemaName});
         }

         return Optional.ofNullable(issue);
      }
   }

   public void createReplicationSlot(String slotName) throws StageException {
      try {
         PreparedStatement preparedStatement = this.connection.prepareStatement("select * from pg_create_logical_replication_slot(?, ?)");

         try {
            preparedStatement.setString(1, slotName);
            preparedStatement.setString(2, this.outputPlugin.getLabel());

            try {
               ResultSet rs = preparedStatement.executeQuery();

               try {
                  while(rs.next()) {
                     if (!slotName.equals(rs.getString(1))) {
                        LOG.error(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_16, new Object[]{slotName, "The query to create a replication slot has returned the name of a different replication slot."}));
                        throw new StageException(PostgresqlErrors.POSTGRES_16, new Object[]{slotName});
                     }

                     LOG.debug("Slot Name: {} {}", rs.getString(1), rs.getString(2));
                  }
               } catch (Throwable var8) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (rs != null) {
                  rs.close();
               }
            } catch (SQLException var9) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
               if (this.checkAvailableReplicationSlots()) {
                  LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_16, var9, new Object[]{slotName, errorInformation}));
                  throw new StageException(PostgresqlErrors.POSTGRES_16, new Object[]{slotName, errorInformation});
               }

               LOG.error(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_17, new Object[]{errorInformation}));
               throw new StageException(PostgresqlErrors.POSTGRES_17, new Object[]{errorInformation});
            }
         } catch (Throwable var10) {
            if (preparedStatement != null) {
               try {
                  preparedStatement.close();
               } catch (Throwable var6) {
                  var10.addSuppressed(var6);
               }
            }

            throw var10;
         }

         if (preparedStatement != null) {
            preparedStatement.close();
         }
      } catch (SQLException var11) {
         LOG.error("Could not create a replication slot.");
         this.encapsulateConnectionErrorIntoStageException(var11);
      }

   }

   private boolean checkAvailableReplicationSlots() {
      int numReplicationSlots = -1;
      int numMaxReplicationSlots = -1;

      PreparedStatement ps;
      ResultSet rs;
      try {
         ps = this.connection.prepareStatement("select count(*) from pg_replication_slots");

         try {
            rs = ps.executeQuery();

            try {
               if (rs.next()) {
                  numReplicationSlots = rs.getInt(1);
               }
            } catch (Throwable var14) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var10) {
                     var14.addSuppressed(var10);
                  }
               }

               throw var14;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var15) {
            if (ps != null) {
               try {
                  ps.close();
               } catch (Throwable var9) {
                  var15.addSuppressed(var9);
               }
            }

            throw var15;
         }

         if (ps != null) {
            ps.close();
         }
      } catch (Exception var16) {
         LOG.warn("Could not retrieve the number of replication slots.");
      }

      try {
         ps = this.connection.prepareStatement("SHOW max_replication_slots");

         try {
            rs = ps.executeQuery();

            try {
               if (rs.next()) {
                  numMaxReplicationSlots = rs.getInt(1);
               }
            } catch (Throwable var11) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var8) {
                     var11.addSuppressed(var8);
                  }
               }

               throw var11;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var12) {
            if (ps != null) {
               try {
                  ps.close();
               } catch (Throwable var7) {
                  var12.addSuppressed(var7);
               }
            }

            throw var12;
         }

         if (ps != null) {
            ps.close();
         }
      } catch (Exception var13) {
         LOG.warn("Could not retrieve the number of maximum replication slots.");
      }

      return numReplicationSlots == -1 || numMaxReplicationSlots == -1 || numReplicationSlots < numMaxReplicationSlots;
   }

   public void grantReplicationSlotRol() throws StageException {
      String userName = this.hikariConfigBean.getUsername().get();

      PreparedStatement preparedStatement;
      String errorInfo;
      try {
         preparedStatement = this.connection.prepareStatement("select ? from pg_user");

         try {
            preparedStatement.setString(1, userName);

            try {
               ResultSet rs = preparedStatement.executeQuery();

               try {
                  while(rs.next()) {
                     if (!userName.equals(rs.getString(1))) {
                        throw new StageException(JdbcErrors.JDBC_615, new Object[]{userName, rs.getString(1)});
                     }
                  }
               } catch (Throwable var12) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var9) {
                        var12.addSuppressed(var9);
                     }
                  }

                  throw var12;
               }

               if (rs != null) {
                  rs.close();
               }
            } catch (SQLException var13) {
               errorInfo = ErrorInformationRetriever.retrieveErrorCause(var13);
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_615, var13, new Object[]{errorInfo}));
               throw new StageException(JdbcErrors.JDBC_615, new Object[]{errorInfo, var13});
            }
         } catch (Throwable var14) {
            if (preparedStatement != null) {
               try {
                  preparedStatement.close();
               } catch (Throwable var8) {
                  var14.addSuppressed(var8);
               }
            }

            throw var14;
         }

         if (preparedStatement != null) {
            preparedStatement.close();
         }
      } catch (SQLException var15) {
         this.encapsulateConnectionErrorIntoStageException(var15);
      }

      try {
         preparedStatement = this.connection.prepareStatement(String.format("grant rds_replication to %s;", userName));

         try {
            try {
               preparedStatement.execute();
            } catch (SQLException var7) {
               errorInfo = ErrorInformationRetriever.retrieveErrorCause(var7);
               LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_14, var7, new Object[]{errorInfo}));
               throw new StageException(PostgresqlErrors.POSTGRES_14, new Object[]{errorInfo, var7});
            }
         } catch (Throwable var10) {
            if (preparedStatement != null) {
               try {
                  preparedStatement.close();
               } catch (Throwable var6) {
                  var10.addSuppressed(var6);
               }
            }

            throw var10;
         }

         if (preparedStatement != null) {
            preparedStatement.close();
         }
      } catch (SQLException var11) {
         this.encapsulateConnectionErrorIntoStageException(var11);
      }

   }

   public LogSequenceNumber createReplicationStream(String startOffset) throws StageException, InterruptedException, TimeoutException, SQLException {
      boolean newSlot = false;
      if (!this.doesReplicationSlotExists(this.slotName)) {
         this.createReplicationSlot(this.slotName);
         this.grantReplicationSlotRol();
         newSlot = true;
      }

      this.obtainReplicationSlotInfo(this.slotName);
      this.connection = this.hikariConfigBean.getConnection(this.uri, this.cdcProperties);
      PGConnection pgConnection = (PGConnection)this.connection.unwrap(PGConnection.class);
      ChainedLogicalStreamBuilder streamBuilder = ((ChainedLogicalStreamBuilder)((ChainedLogicalStreamBuilder)pgConnection.getReplicationAPI().replicationStream().logical().withStatusInterval((int)this.statusInterval, TimeUnit.MILLISECONDS)).withSlotName(this.slotName)).withSlotOption("include-xids", true).withSlotOption("include-timestamp", true).withSlotOption("include-lsn", true).withSlotOption("write-in-chunks", this.configBean.wal2jsonFormat.isChunked()).withSlotOption("format-version", this.configBean.wal2jsonFormat.getVersion());
      if (this.schemasAndTables != null && !this.schemasAndTables.isEmpty()) {
         List qualifiedNames = new ArrayList();
         Iterator var6 = this.schemasAndTables.iterator();

         while(var6.hasNext()) {
            SchemaAndTable schemaAndTable = (SchemaAndTable)var6.next();
            String schemaName = schemaAndTable.getSchema().equals("%") ? "*" : schemaAndTable.getSchema();
            String tableName = schemaAndTable.getTable().equals("%") ? "*" : schemaAndTable.getTable();
            qualifiedNames.add(String.format("%s.%s", schemaName, tableName));
         }

         streamBuilder.withSlotOption("add-tables", String.join(",", qualifiedNames));
      }

      LogSequenceNumber serverFlushedLsn = LogSequenceNumber.valueOf(this.confirmedFlushLSN);
      LogSequenceNumber streamLsn;
      if (newSlot) {
         streamLsn = serverFlushedLsn;
      } else {
         switch (this.configBean.startValue) {
            case LATEST:
               streamLsn = serverFlushedLsn;
               break;
            case LSN:
            case DATE:
               LogSequenceNumber configStartLsn = LogSequenceNumber.valueOf(startOffset);
               if (configStartLsn.asLong() > serverFlushedLsn.asLong()) {
                  streamLsn = configStartLsn;
               } else {
                  streamLsn = serverFlushedLsn;
                  LOG.debug("Configuration Start LSN '{}' is older than server Flushed LSN '{}', this is expected after the first pipeline run", configStartLsn, serverFlushedLsn);
               }
               break;
            default:
               throw new IllegalStateException("Should not happen startValue enum not handled" + this.configBean.startValue);
         }
      }

      streamBuilder.withStartPosition(streamLsn);
      this.stream = streamBuilder.start();
      LOG.debug("Starting the Stream with LSN : {}", streamLsn);
      this.pgWalStatusMgrExecutor.scheduleWithFixedDelay(() -> {
         this.sendUpdates(true);
      }, this.statusInterval, this.statusInterval, TimeUnit.MILLISECONDS);
      this.pgWalStatusMgrExecutor.scheduleWithFixedDelay(this::checkWalSenderActive, 0L, this.statusInterval, TimeUnit.MILLISECONDS);
      return streamLsn;
   }

   public void dropReplicationSlot(String slotName) throws StageException {
      try {
         Connection localConnection = this.hikariConfigBean.getConnection(this.hikariConfigBean.getConnectionString(), this.dmlProperties);

         try {
            PreparedStatement preparedStatement;
            String errorInfo;
            if (this.isReplicationSlotActive(slotName)) {
               try {
                  preparedStatement = localConnection.prepareStatement("select pg_terminate_backend(active_pid) from pg_replication_slots where active = true and slot_name = ?");

                  try {
                     preparedStatement.setString(1, slotName);
                     preparedStatement.execute();
                  } catch (Throwable var11) {
                     if (preparedStatement != null) {
                        try {
                           preparedStatement.close();
                        } catch (Throwable var8) {
                           var11.addSuppressed(var8);
                        }
                     }

                     throw var11;
                  }

                  if (preparedStatement != null) {
                     preparedStatement.close();
                  }
               } catch (SQLException var12) {
                  errorInfo = ErrorInformationRetriever.retrieveErrorCause(var12);
                  LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_18, var12, new Object[]{slotName, errorInfo}));
                  throw new StageException(PostgresqlErrors.POSTGRES_18, new Object[]{slotName, errorInfo, var12});
               }

               this.waitStopReplicationSlot(slotName);
            }

            try {
               preparedStatement = localConnection.prepareStatement("select pg_drop_replication_slot(slot_name) from pg_replication_slots where slot_name = ?");

               try {
                  preparedStatement.setString(1, slotName);
                  preparedStatement.execute();
               } catch (Throwable var9) {
                  if (preparedStatement != null) {
                     try {
                        preparedStatement.close();
                     } catch (Throwable var7) {
                        var9.addSuppressed(var7);
                     }
                  }

                  throw var9;
               }

               if (preparedStatement != null) {
                  preparedStatement.close();
               }
            } catch (SQLException var10) {
               errorInfo = ErrorInformationRetriever.retrieveErrorCause(var10);
               LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_19, var10, new Object[]{slotName, errorInfo}));
               throw new StageException(PostgresqlErrors.POSTGRES_19, new Object[]{slotName, errorInfo, var10});
            }
         } catch (Throwable var13) {
            if (localConnection != null) {
               try {
                  localConnection.close();
               } catch (Throwable var6) {
                  var13.addSuppressed(var6);
               }
            }

            throw var13;
         }

         if (localConnection != null) {
            localConnection.close();
         }
      } catch (SQLException var14) {
         this.encapsulateConnectionErrorIntoStageException(var14);
      }

   }

   public void obtainReplicationSlotInfo(String slotName) throws StageException {
      try {
         Connection localConnection = this.hikariConfigBean.getConnection(this.hikariConfigBean.getConnectionString(), this.dmlProperties);

         try {
            String flushedLabel = "confirmed_flush_lsn";
            boolean hasFlushLsn = false;

            try {
               PreparedStatement preparedStatement = localConnection.prepareStatement("select * from pg_replication_slots where slot_name = ?");

               try {
                  preparedStatement.setString(1, slotName);
                  ResultSet rs = preparedStatement.executeQuery();

                  try {
                     ResultSetMetaData rsmd = rs.getMetaData();
                     int columns = rsmd.getColumnCount();

                     for(int x = 1; x <= columns; ++x) {
                        if (flushedLabel.equals(rsmd.getColumnName(x))) {
                           hasFlushLsn = true;
                           break;
                        }
                     }

                     if (!hasFlushLsn) {
                        LOG.debug("No column: confirmed_flush_lsn found. Using restart_lsn");
                        flushedLabel = "restart_lsn";
                     }

                     while(rs.next()) {
                        this.configuredPlugin = rs.getString("plugin");
                        this.slotActive = rs.getBoolean("active");
                        this.restartLsn = rs.getString("restart_lsn");
                        this.confirmedFlushLSN = rs.getString(flushedLabel);
                        LOG.debug("Restart LSN - {}, Confirmed Flush LSN - {}", this.restartLsn, this.confirmedFlushLSN);
                     }
                  } catch (Throwable var13) {
                     if (rs != null) {
                        try {
                           rs.close();
                        } catch (Throwable var12) {
                           var13.addSuppressed(var12);
                        }
                     }

                     throw var13;
                  }

                  if (rs != null) {
                     rs.close();
                  }
               } catch (Throwable var14) {
                  if (preparedStatement != null) {
                     try {
                        preparedStatement.close();
                     } catch (Throwable var11) {
                        var14.addSuppressed(var11);
                     }
                  }

                  throw var14;
               }

               if (preparedStatement != null) {
                  preparedStatement.close();
               }
            } catch (SQLException var15) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var15);
               LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_06, var15, new Object[]{slotName, errorInformation}));
               throw new StageException(PostgresqlErrors.POSTGRES_06, new Object[]{slotName, errorInformation});
            }
         } catch (Throwable var16) {
            if (localConnection != null) {
               try {
                  localConnection.close();
               } catch (Throwable var10) {
                  var16.addSuppressed(var10);
               }
            }

            throw var16;
         }

         if (localConnection != null) {
            localConnection.close();
         }
      } catch (SQLException var17) {
         this.encapsulateConnectionErrorIntoStageException(var17);
      }

   }

   public boolean isReplicationSlotActive(String slotName) throws StageException {
      this.obtainReplicationSlotInfo(slotName);
      return this.slotActive;
   }

   public boolean doesReplicationSlotExists(String slotName) throws StageException {
      this.obtainReplicationSlotInfo(slotName);
      return this.configuredPlugin != null;
   }

   private void waitStopReplicationSlot(String slotName) throws StageException {
      long startWaitTime = System.currentTimeMillis();
      long timeInWait = 0L;

      boolean stillActive;
      do {
         stillActive = this.isReplicationSlotActive(slotName);
         if (stillActive) {
            ThreadUtil.sleep(100L);
            timeInWait = System.currentTimeMillis() - startWaitTime;
         }
      } while(stillActive && timeInWait <= 30000L);

      if (stillActive) {
         throw new StageException(PostgresqlErrors.POSTGRES_05, new Object[]{slotName});
      }
   }

   public void commitCurrentOffset() throws StageException {
      synchronized(this.sendUpdatesMutex) {
         if (this.getNextLSN() != null && this.getNextLSN().get() != null) {
            LogSequenceNumber lsn = (LogSequenceNumber)this.getNextLSN().get();
            LOG.debug("Flushing LSN end: {}", lsn.asString());
            this.stream.setAppliedLSN(lsn);
            this.stream.setFlushedLSN(lsn);
            this.sendUpdates(false);
         }

      }
   }

   private void sendUpdates(boolean isHeartBeat) {
      synchronized(this.sendUpdatesMutex) {
         try {
            LOG.trace("Sending status updates. Is Heart Beat: {}", isHeartBeat);
            this.stream.forceUpdateStatus();
         } catch (SQLException var5) {
            LOG.error("Error forcing update status");
            this.encapsulateConnectionErrorIntoStageException(var5);
         }

      }
   }

   public void checkWalSenderActive() throws StageException {
      try {
         Connection localConnection = this.hikariConfigBean.getConnection(this.hikariConfigBean.getConnectionString(), this.dmlProperties);

         try {
            PreparedStatement preparedStatement = localConnection.prepareStatement("select * from pg_stat_replication where application_name = ?");

            try {
               preparedStatement.setString(1, this.applicationName);
               ResultSet rs = preparedStatement.executeQuery();

               try {
                  if (rs.next()) {
                     this.isWalSenderActive.set(true);
                     ResultSetMetaData rsmd = rs.getMetaData();
                     Map columnNameToValue = new LinkedHashMap();

                     for(int i = 1; i <= rsmd.getColumnCount(); ++i) {
                        columnNameToValue.put(rsmd.getColumnName(i), (String)Optional.ofNullable(rs.getObject(i)).map(Object::toString).orElse(""));
                     }

                     LOG.trace("Wal Sender is queryable. Result Info : {}", columnNameToValue.entrySet().stream().map((e) -> {
                        return (String)e.getKey() + " = " + (String)e.getValue();
                     }).collect(Collectors.joining(",  ")));
                     Set var10000 = PostgresCDCConstants.WAL_SENDER_STATUS_FIELDS_TO_IGNORE;
                     Objects.requireNonNull(columnNameToValue);
                     var10000.forEach(columnNameToValue::remove);
                     this.walSenderStatusGauge.putAll(columnNameToValue);
                  } else {
                     LOG.warn(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_INIT_13, new Object[]{this.applicationName}));
                     this.isWalSenderActive.set(false);
                  }
               } catch (Throwable var10) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var9) {
                        var10.addSuppressed(var9);
                     }
                  }

                  throw var10;
               }

               if (rs != null) {
                  rs.close();
               }
            } catch (Throwable var11) {
               if (preparedStatement != null) {
                  try {
                     preparedStatement.close();
                  } catch (Throwable var8) {
                     var11.addSuppressed(var8);
                  }
               }

               throw var11;
            }

            if (preparedStatement != null) {
               preparedStatement.close();
            }
         } catch (Throwable var12) {
            if (localConnection != null) {
               try {
                  localConnection.close();
               } catch (Throwable var7) {
                  var12.addSuppressed(var7);
               }
            }

            throw var12;
         }

         if (localConnection != null) {
            localConnection.close();
         }
      } catch (SQLException var13) {
         this.isWalSenderActive.set(false);
         LOG.error("Wal Sender presence cannot be queried", var13);
      }

   }

   public void close() throws SQLException {
      this.pgWalStatusMgrExecutor.shutdown();

      try {
         this.pgWalStatusMgrExecutor.awaitTermination(10L, TimeUnit.SECONDS);
      } catch (InterruptedException var2) {
         LOG.warn("Interrupted the await of heart beat sender shutdown");
         Thread.currentThread().interrupt();
      }

      if (this.connection != null) {
         this.connection.close();
      }

   }

   private ByteBuffer readNonBlocking() throws SQLException {
      return this.stream.readPending();
   }

   public AuroraPostgresLogSequenceNumberWrapper getCurrentLSN() {
      return new AuroraPostgresLogSequenceNumberWrapper(this.stream.getLastReceiveLSN());
   }

   public AuroraPostgresLogSequenceNumberWrapper getNextLSN() {
      return this.nextLSN;
   }

   public void setNextLSN(AuroraPostgresLogSequenceNumberWrapper nextLSN) {
      this.nextLSN = nextLSN;
   }

   public boolean isWalSenderActive() {
      return this.isWalSenderActive.get();
   }

   public List read() {
      AuroraPostgresWalRecord record = null;
      if (!this.isWalSenderActive.get()) {
         LOG.error(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_07, new Object[0]));
         throw new StageException(PostgresqlErrors.POSTGRES_07, new Object[0]);
      } else {
         try {
            ByteBuffer buffer = this.readNonBlocking();
            if (buffer != null) {
               record = new AuroraPostgresWalRecord(buffer, this.getCurrentLSN(), this.configBean.decoderValue, this.configBean.recordContents, this.configBean.wal2jsonFormat);
            }
         } catch (SQLException var6) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
            LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_06, var6, new Object[]{errorInformation}));
            throw new StageException(PostgresqlErrors.POSTGRES_06, new Object[]{errorInformation, var6});
         }

         List recordList;
         if (record != null) {
            recordList = record.toRecordList(this.recordsBuilder);
         } else {
            recordList = null;
         }

         return recordList;
      }
   }

   public JdbcUtil getJdbcUtil() {
      return this.jdbcUtil;
   }

   public Stage.Context getContext() {
      return this.context;
   }

   private void encapsulateConnectionErrorIntoStageException(SQLException e) {
      String errorInfo = ErrorInformationRetriever.retrieveErrorCause(e);
      ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(e);
      LOG.error(ErrorLogFormatter.formatException(errorCode, e, new Object[]{errorInfo}));
      throw new StageException(errorCode, new Object[]{errorInfo, e});
   }
}
