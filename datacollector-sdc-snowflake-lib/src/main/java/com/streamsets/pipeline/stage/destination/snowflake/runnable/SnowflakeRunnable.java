package com.streamsets.pipeline.stage.destination.snowflake.runnable;

import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import com.streamsets.stage.config.triggers.RecordsLoadingState;
import com.streamsets.stage.config.utils.CdcRecordConsolidator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.RecordFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeRunnable implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeRunnable.class);
   public static final String SNOWFLAKE_THREAD_PREFIX = "Snowflake Table Jdbc Runner - ";
   private Target.Context context;
   private int threadNumber;
   private TableDef tableDef;
   private List records;
   private TableDefStore tableDefStore;
   private ColumnsNormalizer columnsNormalizer;
   private CdcRecordConsolidator cdcRecordConsolidator;
   private DriftDetector.Builder driftDetectorBuilder;
   private RecordFormatter.Builder recordFormatterBuilder;
   private GenericObjectPool stageFileAccessorPool;
   private LoadTrigger loadTrigger;
   private StageFilePurger stageFilePurger;
   private ErrorRecordHandler errorRecordHandler;
   private Timer processingTimer;
   private Timer driftTimer;
   private Timer stagingTimer;
   private Timer triggerTimer;

   public static Builder builder() {
      return new Builder();
   }

   private SnowflakeRunnable(Target.Context context, int threadNumber, TableDef tableDef, List records, TableDefStore tableDefStore, ColumnsNormalizer columnsNormalizer, CdcRecordConsolidator cdcRecordConsolidator, DriftDetector.Builder driftDetectorBuilder, RecordFormatter.Builder recordFormatterBuilder, GenericObjectPool stageFileAccessorPool, LoadTrigger loadTrigger, StageFilePurger stageFilePurger, ErrorRecordHandler errorRecordHandler, Timer processingTimer, Timer driftTimer, Timer stagingTimer, Timer triggerTimer) {
      this.context = context;
      this.threadNumber = threadNumber;
      this.tableDef = tableDef;
      this.records = records;
      this.tableDefStore = tableDefStore;
      this.columnsNormalizer = columnsNormalizer;
      this.cdcRecordConsolidator = cdcRecordConsolidator;
      this.driftDetectorBuilder = driftDetectorBuilder;
      this.recordFormatterBuilder = recordFormatterBuilder;
      this.stageFileAccessorPool = stageFileAccessorPool;
      this.loadTrigger = loadTrigger;
      this.stageFilePurger = stageFilePurger;
      this.errorRecordHandler = errorRecordHandler;
      this.processingTimer = processingTimer;
      this.driftTimer = driftTimer;
      this.stagingTimer = stagingTimer;
      this.triggerTimer = triggerTimer;
   }

   public Void call() throws Exception {
      ProcessBatchResult result = null;

      try {
         result = this.processBatch(this.records, this.columnsNormalizer, this.cdcRecordConsolidator, this.driftDetectorBuilder, this.tableDef, this.tableDefStore, this.recordFormatterBuilder, this.driftTimer, this.processingTimer);
         this.records = result.getRecords();
         this.tableDef = result.getTableDef();
         if (!this.records.isEmpty()) {
            long t4 = this.timeNow();
            StageFileAccessor stageFileAccessor = null;

            try {
               stageFileAccessor = (StageFileAccessor)this.stageFileAccessorPool.borrowObject();
               String stagedFile = stageFileAccessor.write(this.records);
               long t5 = this.timeNow();
               this.stagingTimer.update(t5 - t4, TimeUnit.MILLISECONDS);

               try {
                  LoadedRecordsInformation recordsInformation = this.loadTrigger.process(this.tableDef, stagedFile);
                  long t6 = this.timeNow();
                  this.triggerTimer.update(t6 - t5, TimeUnit.MILLISECONDS);
                  int recordsLoaded = recordsInformation.getNumRecordsLoaded();
                  if (recordsLoaded != -1) {
                     if (recordsLoaded != this.records.size()) {
                        if (recordsInformation.getRecordsLoadingState() == RecordsLoadingState.UNSUCCESSFUL) {
                           this.errorRecordHandler.onError(DataLoadingErrors.DATA_LOADING_41, new Object[]{stagedFile, recordsLoaded, this.records.size(), recordsInformation.getAdditionalInformation()});
                           throw new StageException(DataLoadingErrors.DATA_LOADING_41, new Object[]{stagedFile, recordsLoaded, this.records.size(), recordsInformation.getAdditionalInformation()});
                        }

                        this.errorRecordHandler.onError(DataLoadingErrors.DATA_LOADING_40, new Object[]{stagedFile, recordsLoaded, this.records.size(), this.tableDef.getName()});
                        throw new StageException(DataLoadingErrors.DATA_LOADING_40, new Object[]{stagedFile, recordsLoaded, this.records.size(), this.tableDef.getName()});
                     }

                     String errorInformation;
                     try {
                        this.stageFilePurger.purge(stagedFile);
                     } catch (StageException var22) {
                        if (this.isConnectionError(var22)) {
                           throw var22;
                        }

                        errorInformation = ErrorInformationRetriever.retrieveErrorCause(var22);
                        LOG.warn(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_38, var22, new Object[]{stagedFile, errorInformation}));
                        this.errorRecordHandler.onError(Errors.SNOWFLAKE_38, new Object[]{stagedFile, errorInformation});
                     } catch (Exception var23) {
                        errorInformation = ErrorInformationRetriever.retrieveErrorCause(var23);
                        LOG.warn(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_38, var23, new Object[]{stagedFile, errorInformation}));
                        this.errorRecordHandler.onError(Errors.SNOWFLAKE_38, new Object[]{stagedFile, errorInformation});
                     }
                  }
               } catch (StageException var24) {
                  if (this.isConnectionError(var24)) {
                     throw var24;
                  }

                  LOG.error(ErrorLogFormatter.formatException(var24.getErrorCode(), var24, var24.getParams()));
                  LOG.trace("Records: {}. ", this.records);
                  this.errorRecordHandler.onError(this.records, var24);
               }
            } catch (StageException var25) {
               throw var25;
            } catch (Exception var26) {
               LOG.warn("Could not get an instance of Stage File Accessor. Thread name: {}, Thread number: {}\nReason: {}", new Object[]{Thread.currentThread().getName(), this.threadNumber, var26});
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var26);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_59, var26, new Object[]{errorInformation}));
               this.errorRecordHandler.onError(this.records, new StageException(Errors.SNOWFLAKE_59, new Object[]{errorInformation}));
            } finally {
               if (stageFileAccessor != null) {
                  this.stageFileAccessorPool.returnObject(stageFileAccessor);
               } else {
                  LOG.warn("Stage File Accessor is NULL so cannot return it to the pool");
               }

            }
         }
      } catch (StageException var28) {
         if (this.isConnectionError(var28)) {
            throw var28;
         }

         LOG.debug("Exception when performing process batch in snowflake runnable: ", ErrorInformationRetriever.retrieveErrorCause(var28));
         this.errorRecordHandler.onError(this.records, var28);
      }

      return null;
   }

   private boolean isConnectionError(StageException ex) {
      switch (ex.getErrorCode().getCode()) {
         case "SNOWFLAKE_110":
         case "SNOWFLAKE_111":
         case "SNOWFLAKE_112":
         case "SNOWFLAKE_113":
            return true;
         default:
            return false;
      }
   }

   protected ProcessBatchResult processBatch(List records, ColumnsNormalizer columnsNormalizer, CdcRecordConsolidator cdcRecordConsolidator, DriftDetector.Builder driftDetectorBuilder, TableDef tableDef, TableDefStore tableDefStore, RecordFormatter.Builder recordFormatterBuilder, Timer driftTimer, Timer processingTimer) throws StageException {
      long t0 = this.timeNow();
      columnsNormalizer.normalize(records);
      if (cdcRecordConsolidator != null || driftDetectorBuilder != null) {
         columnsNormalizer.normalizeJdbcHeaderMetadata(records, tableDef.getName());
      }

      if (cdcRecordConsolidator != null) {
         records = cdcRecordConsolidator.consolidate(records, tableDef.getName());
      }

      long t1;
      if (driftDetectorBuilder != null) {
         DriftDetector driftDetector = driftDetectorBuilder.build(tableDef);
         t1 = this.timeNow();
         DriftDetector.DriftResult result = driftDetector.process(records);
         if (!result.getNewColumns().isEmpty() || !result.getNewPrimaryKeyColumns().isEmpty()) {
            tableDef = tableDefStore.queryDriftChanges(tableDef, result);
         }

         records = result.getRecords();
         long t2 = this.timeNow();
         driftTimer.update(t2 - t1, TimeUnit.MILLISECONDS);
      }

      RecordFormatter formatter = recordFormatterBuilder.build(tableDef);
      records = formatter.format(records);
      t1 = this.timeNow();
      processingTimer.update(t1 - t0, TimeUnit.MILLISECONDS);
      return new ProcessBatchResult(tableDef, records);
   }

   private long timeNow() {
      return System.currentTimeMillis();
   }

   // $FF: synthetic method
   SnowflakeRunnable(Target.Context x0, int x1, TableDef x2, List x3, TableDefStore x4, ColumnsNormalizer x5, CdcRecordConsolidator x6, DriftDetector.Builder x7, RecordFormatter.Builder x8, GenericObjectPool x9, LoadTrigger x10, StageFilePurger x11, ErrorRecordHandler x12, Timer x13, Timer x14, Timer x15, Timer x16, Object x17) {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8, x9, x10, x11, x12, x13, x14, x15, x16);
   }

   public static class Builder {
      private Target.Context context;
      private int threadNumber;
      private TableDef tableDef;
      private List records;
      private TableDefStore tableDefStore;
      private ColumnsNormalizer columnsNormalizer;
      private CdcRecordConsolidator cdcRecordConsolidator;
      private DriftDetector.Builder driftDetectorBuilder;
      private RecordFormatter.Builder recordFormatterBuilder;
      private GenericObjectPool stageFileAccessorPool;
      private LoadTrigger loadTrigger;
      private StageFilePurger stageFilePurger;
      private ErrorRecordHandler errorRecordHandler;
      private Timer processingTimer;
      private Timer driftTimer;
      private Timer stagingTimer;
      private Timer triggerTimer;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setThreadNumber(int threadNumber) {
         this.threadNumber = threadNumber;
         return this;
      }

      public Builder setTableDef(TableDef tableDef) {
         this.tableDef = tableDef;
         return this;
      }

      public Builder setRecords(List records) {
         this.records = records;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public Builder setColumnsNormalizer(ColumnsNormalizer columnsNormalizer) {
         this.columnsNormalizer = columnsNormalizer;
         return this;
      }

      public Builder setCdcRecordConsolidator(CdcRecordConsolidator cdcRecordConsolidator) {
         this.cdcRecordConsolidator = cdcRecordConsolidator;
         return this;
      }

      public Builder setDriftDetectorBuilder(DriftDetector.Builder driftDetectorBuilder) {
         this.driftDetectorBuilder = driftDetectorBuilder;
         return this;
      }

      public Builder setRecordFormatterBuilder(RecordFormatter.Builder recordFormatterBuilder) {
         this.recordFormatterBuilder = recordFormatterBuilder;
         return this;
      }

      public Builder setStageFileAccessorPool(GenericObjectPool stageFileAccessorPool) {
         this.stageFileAccessorPool = stageFileAccessorPool;
         return this;
      }

      public Builder setLoadTrigger(LoadTrigger loadTrigger) {
         this.loadTrigger = loadTrigger;
         return this;
      }

      public Builder setStageFilePurger(StageFilePurger stageFilePurger) {
         this.stageFilePurger = stageFilePurger;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public Builder setProcessingTimer(Timer processingTimer) {
         this.processingTimer = processingTimer;
         return this;
      }

      public Builder setDriftTimer(Timer driftTimer) {
         this.driftTimer = driftTimer;
         return this;
      }

      public Builder setStagingTimer(Timer stagingTimer) {
         this.stagingTimer = stagingTimer;
         return this;
      }

      public Builder setTriggerTimer(Timer triggerTimer) {
         this.triggerTimer = triggerTimer;
         return this;
      }

      public SnowflakeRunnable build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.threadNumber >= 0, "thread number cannot be < 0");
         Preconditions.checkState(this.tableDef != null, "tableDef cannot be NULL");
         Preconditions.checkState(this.records != null, "records cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         Preconditions.checkState(this.columnsNormalizer != null, "columnsNormalizer cannot be NULL");
         Preconditions.checkState(this.recordFormatterBuilder != null, "recordFormatterBuilder cannot be NULL");
         Preconditions.checkState(this.stageFileAccessorPool != null, "stageFileAccessorPool cannot be NULL");
         Preconditions.checkState(this.loadTrigger != null, "loadTrigger cannot be NULL");
         Preconditions.checkState(this.stageFilePurger != null, "stageFilePurger cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         Preconditions.checkState(this.processingTimer != null, "processingTimer cannot be NULL");
         Preconditions.checkState(this.stagingTimer != null, "stagingTimer cannot be NULL");
         Preconditions.checkState(this.triggerTimer != null, "triggerTimer cannot be NULL");
         return new SnowflakeRunnable(this.context, this.threadNumber, this.tableDef, this.records, this.tableDefStore, this.columnsNormalizer, this.cdcRecordConsolidator, this.driftDetectorBuilder, this.recordFormatterBuilder, this.stageFileAccessorPool, this.loadTrigger, this.stageFilePurger, this.errorRecordHandler, this.processingTimer, this.driftTimer, this.stagingTimer, this.triggerTimer);
      }
   }

   static class ProcessBatchResult {
      private final TableDef tableDef;
      private final List records;

      public ProcessBatchResult(TableDef tableDef, List records) {
         this.tableDef = tableDef;
         this.records = records;
      }

      public TableDef getTableDef() {
         return this.tableDef;
      }

      public List getRecords() {
         return this.records;
      }
   }
}
