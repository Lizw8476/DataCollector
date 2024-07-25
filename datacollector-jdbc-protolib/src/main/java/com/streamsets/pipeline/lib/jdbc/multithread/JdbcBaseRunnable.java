package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.cache.JdbcTableReadContextInvalidationListener;
import com.streamsets.pipeline.lib.jdbc.multithread.cache.JdbcTableReadContextLoader;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcELEvalContext;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class JdbcBaseRunnable implements Runnable, JdbcRunnable {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcBaseRunnable.class);
   private static final long ACQUIRE_TABLE_SLEEP_INTERVAL = 5L;
   static final String THREAD_NAME = "Thread Name";
   public static final String CURRENT_TABLE = "Current Table";
   static final String TABLES_OWNED_COUNT = "Tables Owned";
   static final String STATUS = "Status";
   private static final String LAST_RATE_LIMIT_WAIT_TIME = "Last Rate Limit Wait (sec)";
   public static final String TABLE_METRICS = "Table Metrics for Thread - ";
   public static final String TABLE_JDBC_THREAD_PREFIX = "Table Jdbc Runner - ";
   protected final PushSource.Context context;
   protected final Map offsets;
   private final LoadingCache tableReadContextCache;
   private MultithreadedTableProvider tableProvider;
   protected final int threadNumber;
   private final int batchSize;
   protected final TableJdbcConfigBean tableJdbcConfigBean;
   protected final CommonSourceConfigBean commonSourceConfigBean;
   private final TableJdbcELEvalContext tableJdbcELEvalContext;
   private final ConnectionManager connectionManager;
   protected final ErrorRecordHandler errorRecordHandler;
   private final Map gaugeMap;
   protected TableRuntimeContext tableRuntimeContext;
   private long lastQueryIntervalTime;
   protected TableReadContext tableReadContext;
   private int numSQLErrors;
   private SQLException firstSqlException;
   private final RateLimiter queryRateLimiter;
   private boolean isReconnect;
   protected final JdbcUtil jdbcUtil;

   public JdbcBaseRunnable(PushSource.Context context, int threadNumber, int batchSize, Map offsets, MultithreadedTableProvider tableProvider, ConnectionManager connectionManager, TableJdbcConfigBean tableJdbcConfigBean, CommonSourceConfigBean commonSourceConfigBean, CacheLoader tableCacheLoader, RateLimiter queryRateLimiter) {
      this(context, threadNumber, batchSize, offsets, tableProvider, connectionManager, tableJdbcConfigBean, commonSourceConfigBean, tableCacheLoader, queryRateLimiter, false);
   }

   public JdbcBaseRunnable(PushSource.Context context, int threadNumber, int batchSize, Map offsets, MultithreadedTableProvider tableProvider, ConnectionManager connectionManager, TableJdbcConfigBean tableJdbcConfigBean, CommonSourceConfigBean commonSourceConfigBean, CacheLoader tableCacheLoader, RateLimiter queryRateLimiter, boolean isReconnect) {
      this.numSQLErrors = 0;
      this.firstSqlException = null;
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
      this.context = context;
      this.threadNumber = threadNumber;
      this.lastQueryIntervalTime = -1L;
      this.batchSize = batchSize;
      this.tableJdbcELEvalContext = new TableJdbcELEvalContext(context, context.createELVars());
      this.offsets = offsets;
      this.tableProvider = tableProvider;
      this.tableJdbcConfigBean = tableJdbcConfigBean;
      this.commonSourceConfigBean = commonSourceConfigBean;
      this.connectionManager = connectionManager;
      this.tableReadContextCache = this.buildReadContextCache(tableCacheLoader);
      this.errorRecordHandler = new DefaultErrorRecordHandler(context, (ToErrorContext)context);
      this.numSQLErrors = 0;
      this.firstSqlException = null;
      this.isReconnect = isReconnect;
      this.gaugeMap = (Map)context.createGauge("Table Metrics for Thread - " + threadNumber).getValue();
      this.queryRateLimiter = queryRateLimiter;
   }

   public LoadingCache getTableReadContextCache() {
      return this.tableReadContextCache;
   }

   public void run() {
      Thread.currentThread().setName("Table Jdbc Runner - " + this.threadNumber);
      this.initGaugeIfNeeded();

      while(!this.context.isStopped()) {
         this.generateBatchAndCommitOffset(this.context.startBatch());
      }

   }

   private LoadingCache buildReadContextCache(CacheLoader tableCacheLoader) {
      CacheBuilder resultSetCacheBuilder = CacheBuilder.newBuilder().removalListener(new JdbcTableReadContextInvalidationListener());
      if (this.tableJdbcConfigBean.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES) {
         if (this.tableJdbcConfigBean.resultCacheSize > 0) {
            resultSetCacheBuilder = resultSetCacheBuilder.maximumSize((long)this.tableJdbcConfigBean.resultCacheSize);
         }
      } else {
         resultSetCacheBuilder = resultSetCacheBuilder.maximumSize(1L);
      }

      return tableCacheLoader != null ? resultSetCacheBuilder.build(tableCacheLoader) : resultSetCacheBuilder.build(new JdbcTableReadContextLoader(this.connectionManager, this.offsets, this.tableJdbcConfigBean.fetchSize, this.tableJdbcConfigBean.queryTimeout, this.tableJdbcConfigBean.quoteChar.getQuoteCharacter(), this.tableJdbcELEvalContext, this.isReconnect, this.getContext()));
   }

   private void initGaugeIfNeeded() {
      this.gaugeMap.put("Thread Name", Thread.currentThread().getName());
      this.gaugeMap.put("Status", "");
      this.gaugeMap.put("Tables Owned", this.tableReadContextCache.size());
      this.gaugeMap.put("Current Table", "");
   }

   private void updateGauge(Status status) {
      this.gaugeMap.put("Status", status.name());
      this.gaugeMap.put("Current Table", Optional.ofNullable(this.tableRuntimeContext).map(TableRuntimeContext::getQualifiedName).orElse(""));
      this.gaugeMap.put("Tables Owned", this.tableProvider.getOwnedTablesQueue().size());
   }

   @VisibleForTesting
   protected void generateBatchAndCommitOffset(BatchContext batchContext) {
      int recordsRead = 0;
      int recordsGenerated = 0;
      int eventCount = 0;

      while(true) {
         try {
            if (this.tableRuntimeContext == null) {
               this.tableRuntimeContext = this.tableProvider.nextTable(this.threadNumber);
               if (this.tableRuntimeContext != null) {
                  continue;
               }

               boolean uninterrupted = (Boolean)this.getContext().localIdleCall(() -> {
                  return ThreadUtil.sleep(5L);
               }, (i) -> {
                  return true;
               }, "thread.sleep({})", new Object[]{5L});
               if (!uninterrupted) {
                  LOG.trace("Interrupted which trying to acquire table");
               }

               if (uninterrupted && this.tableRuntimeContext != null) {
                  continue;
               }

               return;
            }

            this.updateGauge(JdbcBaseRunnable.Status.QUERYING_TABLE);
            this.tableReadContext = this.getOrLoadTableReadContext();
            ResultSet rs = this.tableReadContext.getResultSet();
            boolean resultSetEndReached = false;

            try {
               this.updateGauge(JdbcBaseRunnable.Status.GENERATING_BATCH);

               while(recordsRead < this.batchSize) {
                  if (this.tableReadContext.hasFirstRecord() && !this.tableReadContext.isFirstRecordRead()) {
                     this.tableReadContext.setFirstRecordRead(true);
                  } else {
                     if (rs.isClosed() || !rs.next()) {
                        if (rs.isClosed()) {
                           LOG.trace("ResultSet is closed");
                        }

                        resultSetEndReached = true;
                        break;
                     }

                     Map currentRecordOffset = this.getCurrentRecordOffset(rs);
                     boolean lastOffsetExceeded = this.tableProvider.whetherLastOffsetExceeded(this.tableRuntimeContext.getSourceTableContext().getOffsetColumnToEndOffset(), currentRecordOffset, this.tableRuntimeContext.getSourceTableContext().getColumnToType());
                     if (lastOffsetExceeded) {
                        LOG.trace("ResultSet End Reached is marked True as Origin reached the Last Offset to be processed.");
                        resultSetEndReached = true;
                        break;
                     }
                  }

                  ++recordsRead;
                  if (this.processRecord(rs, this.tableRuntimeContext, batchContext)) {
                     ++recordsGenerated;
                  }
               }

               LOG.trace("{} records generated", recordsGenerated);
               LOG.trace("{} records read", recordsRead);
               if (this.commonSourceConfigBean.enableSchemaChanges && this.generateSchemaChanges(batchContext)) {
                  ++eventCount;
               }

               this.tableRuntimeContext.setResultSetProduced(true);
               this.numSQLErrors = 0;
               this.firstSqlException = null;
               AtomicBoolean tableFinished = new AtomicBoolean(false);
               AtomicBoolean schemaFinished = new AtomicBoolean(false);
               List schemaFinishedTables = new LinkedList();
               this.tableProvider.reportDataOrNoMoreData(this.tableRuntimeContext, recordsRead, this.batchSize, resultSetEndReached, tableFinished, schemaFinished, schemaFinishedTables);
               if (tableFinished.get()) {
                  TableFinishedEvent.createTableFinishedEvent(this.context, batchContext, this.tableRuntimeContext);
                  ++eventCount;
               }

               if (schemaFinished.get()) {
                  SchemaFinishedEvent.createSchemaFinishedEvent(this.context, batchContext, this.tableRuntimeContext, schemaFinishedTables);
                  ++eventCount;
               }
            } finally {
               if (resultSetEndReached) {
                  this.tableReadContext.closeResultSet();
               }

               this.handlePostBatchAsNeeded(resultSetEndReached, recordsRead, eventCount, batchContext);
            }
         } catch (SQLException var17) {
            this.cleanUpAfterGeneratingBatchError(var17);
            this.handleSqlException(var17);
         } catch (ExecutionException var18) {
            this.cleanUpAfterGeneratingBatchError(var18);
            if (var18.getCause() instanceof SQLException) {
               this.handleSqlException((SQLException)var18.getCause());
            } else {
               this.handleStageError(JdbcErrors.JDBC_67, var18);
            }
         } catch (StageException var19) {
            this.cleanUpAfterGeneratingBatchError(var19);
            throw var19;
         } catch (InterruptedException var20) {
            this.cleanUpAfterGeneratingBatchError(var20);
            LOG.error("Thread {} interrupted", this.gaugeMap.get("Thread Name"));
         }

         return;
      }
   }

   private Map getCurrentRecordOffset(ResultSet rs) throws SQLException {
      Map currentOffset = new HashMap();
      LinkedHashMap fields = this.jdbcUtil.resultSetToFields(rs, this.commonSourceConfigBean, this.errorRecordHandler, this.tableJdbcConfigBean.unknownTypeAction, this.getVendor());
      this.tableRuntimeContext.getSourceTableContext().getOffsetColumnToEndOffset().forEach((col, offset) -> {
         if (fields.containsKey(col)) {
            Field.Type type = ((Field)fields.get(col)).getType();
            currentOffset.put(col, type.ordinal() != Type.DATE.ordinal() && type.ordinal() != Type.DATETIME.ordinal() ? ((Field)fields.get(col)).getValueAsString() : String.valueOf(((Field)fields.get(col)).getValueAsDate().getTime()));
         }

      });
      return currentOffset;
   }

   private Stage.Context getContext() {
      return this.context;
   }

   protected boolean processRecord(ResultSet resultSet, TableRuntimeContext tableRuntimeContext, BatchContext batchContext) throws SQLException {
      this.createAndAddRecord(resultSet, tableRuntimeContext, batchContext);
      return true;
   }

   private void cleanUpAfterGeneratingBatchError(Exception e) {
      LOG.error("Error happened", e);
      this.tableReadContextCache.invalidateAll();
      this.connectionManager.closeConnection();
      if (this.tableRuntimeContext != null) {
         TableContext table = this.tableRuntimeContext.getSourceTableContext();
         if (this.commonSourceConfigBean.allowLateTable && !this.tableProvider.getActiveRuntimeContexts().containsKey(table)) {
            this.tableRuntimeContext = null;
         }
      }

   }

   private void handleSqlException(SQLException sqlE) {
      ++this.numSQLErrors;
      if (this.numSQLErrors == 1) {
         this.firstSqlException = sqlE;
      }

      if (this.numSQLErrors < this.commonSourceConfigBean.numSQLErrorRetries) {
         LOG.error("SQL Exception happened : {}, will retry. Retries Count : {}, Max Retries Count : {}", new Object[]{ErrorInformationRetriever.retrieveErrorCause(sqlE), this.numSQLErrors, this.commonSourceConfigBean.numSQLErrorRetries});
      } else {
         LOG.error("Maximum SQL Error Retries {} exhausted", this.commonSourceConfigBean.numSQLErrorRetries);
         this.handleStageError(JdbcErrors.JDBC_78, this.firstSqlException);
      }

   }

   private void calculateEvictTableFlag(AtomicBoolean evictTableReadContext, TableReadContext tableReadContext) {
      if (tableReadContext.isNeverEvict()) {
         evictTableReadContext.set(false);
      } else {
         boolean shouldEvict = evictTableReadContext.get();
         boolean isNumberOfBatchesReached = this.tableJdbcConfigBean.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES && this.tableJdbcConfigBean.numberOfBatchesFromRs > 0 && tableReadContext.getNumberOfBatches() >= this.tableJdbcConfigBean.numberOfBatchesFromRs;
         evictTableReadContext.set(shouldEvict || isNumberOfBatchesReached);
      }
   }

   protected void handlePostBatchAsNeeded(boolean resultSetEndReached, int recordCount, int eventCount, BatchContext batchContext) {
      AtomicBoolean shouldEvict = new AtomicBoolean(resultSetEndReached);
      if (recordCount > 0) {
         this.tableRuntimeContext.getSourceTableContext().clearStartOffset();
      }

      if (recordCount > 0 || eventCount > 0) {
         TableReadContext tableReadContext = (TableReadContext)this.tableReadContextCache.getIfPresent(this.tableRuntimeContext);
         Optional.ofNullable(tableReadContext).ifPresent((readContext) -> {
            readContext.addProcessingMetrics(1, (long)recordCount);
            LOG.debug("Table {} read batches={} and records={}", new Object[]{this.tableRuntimeContext.getQualifiedName(), readContext.getNumberOfBatches(), readContext.getNumberOfRecords()});
            this.calculateEvictTableFlag(shouldEvict, tableReadContext);
         });
         this.updateGauge(JdbcBaseRunnable.Status.BATCH_GENERATED);
         if (this.tableRuntimeContext.isUsingNonIncrementalLoad()) {
            this.context.processBatch(batchContext);
         } else {
            String offsetValue = (String)this.offsets.get(this.tableRuntimeContext.getOffsetKey());
            this.context.processBatch(batchContext, this.tableRuntimeContext.getOffsetKey(), offsetValue);
         }
      }

      if (this.tableRuntimeContext.isUsingNonIncrementalLoad()) {
         String offsetValue = createNonIncrementalLoadOffsetValue(resultSetEndReached);
         this.context.commitOffset(this.tableRuntimeContext.getOffsetKey(), offsetValue);
      }

      if (shouldEvict.get()) {
         this.tableReadContextCache.invalidate(this.tableRuntimeContext);
         this.tableProvider.releaseOwnedTable(this.tableRuntimeContext, this.threadNumber);
         this.tableRuntimeContext = null;
      } else if (this.tableJdbcConfigBean.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES && !this.tableRuntimeContext.isUsingNonIncrementalLoad()) {
         this.tableRuntimeContext = null;
      }

      List removedPartitions = this.tableProvider.getAndClearRemovedPartitions();
      if (removedPartitions != null && removedPartitions.size() > 0) {
         Iterator var11 = removedPartitions.iterator();

         while(var11.hasNext()) {
            TableRuntimeContext partition = (TableRuntimeContext)var11.next();
            LOG.debug("Removing offset entry for partition {} since it has been removed from the table provider", partition.getDescription());
            this.context.commitOffset(partition.getOffsetKey(), null);
         }
      }

   }

   private static String createNonIncrementalLoadOffsetValue(boolean completed) {
      Map offsets = new HashMap();
      offsets.put("completed", String.valueOf(completed));
      return OffsetQueryUtil.getSourceKeyOffsetsRepresentation(offsets);
   }

   private static void initTableEvalContextForProduce(TableJdbcELEvalContext tableJdbcELEvalContext, TableRuntimeContext tableContext, Calendar calendar) {
      tableJdbcELEvalContext.setCalendar(calendar);
      tableJdbcELEvalContext.setTime(calendar.getTime());
      tableJdbcELEvalContext.setTableContext(tableContext);
   }

   private void waitIfNeeded() throws InterruptedException {
      if (this.queryRateLimiter != null) {
         this.updateGauge(JdbcBaseRunnable.Status.WAITING_FOR_RATE_LIMIT_PERMIT);
         double waitTime = (Double)this.getContext().localIdleCall(() -> {
            return this.queryRateLimiter.acquire();
         }, (i) -> {
            return true;
         }, "Waiting due to query rate limits", new Object[0]);
         this.updateGauge(JdbcBaseRunnable.Status.ACQUIRED_RATE_LIMIT_PERMIT);
         this.gaugeMap.put("Last Rate Limit Wait (sec)", waitTime);
      } else {
         LOG.debug("No query rate limiter in effect; not waiting");
      }

   }

   private TableReadContext getOrLoadTableReadContext() throws ExecutionException, InterruptedException {
      initTableEvalContextForProduce(this.tableJdbcELEvalContext, this.tableRuntimeContext, Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.tableJdbcConfigBean.timeZoneID))));
      TableReadContext tableReadContext = (TableReadContext)this.tableReadContextCache.getIfPresent(this.tableRuntimeContext);
      LOG.trace("Selected table : '{}' for generating records", this.tableRuntimeContext.getDescription());
      if (tableReadContext == null) {
         this.waitIfNeeded();
         initTableEvalContextForProduce(this.tableJdbcELEvalContext, this.tableRuntimeContext, Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.tableJdbcConfigBean.timeZoneID))));
         tableReadContext = (TableReadContext)this.tableReadContextCache.get(this.tableRuntimeContext);
         this.lastQueryIntervalTime = System.currentTimeMillis();
      }

      return tableReadContext;
   }

   private void handleStageError(ErrorCode errorCode, Exception e) {
      String errorMessage = e instanceof SQLException ? ErrorInformationRetriever.retrieveErrorCause(e) : "Failure Happened";
      LOG.error(errorMessage, e);

      try {
         this.errorRecordHandler.onError(errorCode, new Object[]{e});
      } catch (StageException var5) {
         LOG.error("Error when routing to stage error", var5);
         Throwables.propagate(var5);
      }

   }

   protected DatabaseVendor getVendor() {
      return this.connectionManager.getVendor();
   }

   protected void setPrimaryKeysInformation(Record record, int op, TableContext tableContext, LinkedHashMap fields) {
      record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), tableContext.getPrimaryKeysMetaData().getPrimaryKeyJson());
      if (op == 3 || op == 5) {
         Iterator var5 = tableContext.getPrimaryKeys().iterator();

         while(var5.hasNext()) {
            String primaryKey = (String)var5.next();
            String field = ((Field)fields.get(primaryKey)).getValueAsString();
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get(primaryKey), field);
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(primaryKey), field);
         }
      }

   }

   public int getNumSQLErrors() {
      return this.numSQLErrors;
   }

   private static enum Status {
      WAITING_FOR_RATE_LIMIT_PERMIT,
      ACQUIRED_RATE_LIMIT_PERMIT,
      QUERYING_TABLE,
      GENERATING_BATCH,
      BATCH_GENERATED;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{WAITING_FOR_RATE_LIMIT_PERMIT, ACQUIRED_RATE_LIMIT_PERMIT, QUERYING_TABLE, GENERATING_BATCH, BATCH_GENERATED};
      }
   }
}
