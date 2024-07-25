package com.streamsets.pipeline.stage.destination.datawarehouse;

import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFilePurger;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFileWriter;
import com.streamsets.pipeline.lib.datawarehouse.drift.DriftDetector;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureStorageErrors;
import com.streamsets.pipeline.lib.datawarehouse.record.RecordFormatter;
import com.streamsets.pipeline.lib.datawarehouse.sql.LoadTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnsNormalizer;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.TableDefStore;
import com.streamsets.pipeline.lib.datawarehouse.utils.CdcRecordConsolidator;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.TableConfig;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureDataWarehouseRunnable implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(AzureDataWarehouseRunnable.class);
   public static final String DATA_WAREHOUSE_THREAD_PREFIX = "Data Warehouse Table Jdbc Runner - ";
   private Target.Context context;
   private int threadNumber;
   private TableDef tableDef;
   private List records;
   private GenericObjectPool stageFileWriterPool;
   private ColumnsNormalizer columnsNormalizer;
   private LoadTrigger loadTrigger;
   private RecordFormatter.Builder recordFormatterBuilder;
   private TableDefStore tableDefStore;
   private DriftDetector.Builder driftDetectorBuilder;
   private StageFilePurger stageFilePurger;
   private TableConfig tableConfigs;
   private CdcRecordConsolidator cdcRecordConsolidator;
   private ErrorRecordHandler errorRecordHandler;
   private Timer processingTimer;
   private Timer driftTimer;
   private Timer stagingTimer;
   private Timer triggerTimer;

   public static Builder builder() {
      return new Builder();
   }

   private AzureDataWarehouseRunnable(Target.Context context, int threadNumber, TableDef tableDef, List records, GenericObjectPool stageFileWriterPool, ColumnsNormalizer columnsNormalizer, RecordFormatter.Builder recordFormatterBuilder, LoadTrigger loadTrigger, StageFilePurger stageFilePurger, DriftDetector.Builder driftDetectorBuilder, TableDefStore tableDefStore, TableConfig tableConfigs, ErrorRecordHandler errorRecordHandler, Timer processingTimer, Timer driftTimer, Timer stagingTimer, Timer triggerTimer, CdcRecordConsolidator cdcRecordConsolidator) {
      this.context = context;
      this.threadNumber = threadNumber;
      this.tableDef = tableDef;
      this.records = records;
      this.stageFileWriterPool = stageFileWriterPool;
      this.columnsNormalizer = columnsNormalizer;
      this.recordFormatterBuilder = recordFormatterBuilder;
      this.loadTrigger = loadTrigger;
      this.stageFilePurger = stageFilePurger;
      this.driftDetectorBuilder = driftDetectorBuilder;
      this.tableDefStore = tableDefStore;
      this.tableConfigs = tableConfigs;
      this.errorRecordHandler = errorRecordHandler;
      this.processingTimer = processingTimer;
      this.driftTimer = driftTimer;
      this.stagingTimer = stagingTimer;
      this.triggerTimer = triggerTimer;
      this.cdcRecordConsolidator = cdcRecordConsolidator;
   }

   public Void call() {
      try {
         this.records = this.normalizeColumns(this.records, this.columnsNormalizer);
         if (this.cdcRecordConsolidator != null) {
            LOG.debug("Consolidating CDC records");
            this.records = this.cdcRecordConsolidator.consolidate(this.records, this.tableDef.getName());
         }

         ProcessBatchResult result = this.processBatch(this.records, this.tableDef, this.recordFormatterBuilder, this.processingTimer);
         this.records = result.getRecords();
         this.tableDef = result.getTableDef();
         this.tableDef.setColumns(this.tableDef.getColumns());
         this.tableDef.setPrimaryKeyColumns(this.tableDef.getPrimaryKeyColumns());
         if (!this.records.isEmpty()) {
            long t4 = this.timeNow();
            StageFileWriter stageFileWriter = null;

            try {
               stageFileWriter = (StageFileWriter)this.stageFileWriterPool.borrowObject();
               String stagedFile = stageFileWriter.write(this.records);
               long t5 = this.timeNow();
               this.stagingTimer.update(t5 - t4, TimeUnit.MILLISECONDS);

               try {
                  this.loadTrigger.process(this.tableDef, stagedFile);
                  long t6 = this.timeNow();
                  this.triggerTimer.update(t6 - t5, TimeUnit.MILLISECONDS);

                  try {
                     this.stageFilePurger.purge(stagedFile);
                  } catch (Exception var17) {
                     this.errorRecordHandler.onError(AzureStorageErrors.AZURE_STORAGE_04, new Object[]{var17});
                  }
               } catch (StageException var18) {
                  LOG.debug("Exception when performing load trigger: ", var18);
                  this.errorRecordHandler.onError(this.records, new StageException(AzureStorageErrors.AZURE_STORAGE_02, new Object[]{var18.getMessage()}));
               }
            } catch (Exception var19) {
               LOG.debug("Could not get an instance of Stage File Writer. Thread name: {}, Thread number: {}", Thread.currentThread().getName(), this.threadNumber);
               this.errorRecordHandler.onError(this.records, new StageException(AzureStorageErrors.AZURE_STORAGE_07, new Object[]{var19.getMessage()}));
            } finally {
               if (stageFileWriter != null) {
                  this.stageFileWriterPool.returnObject(stageFileWriter);
               } else {
                  LOG.warn("Stage File Writer is NULL so cannot return it to the pool");
               }

            }
         }
      } catch (StageException var21) {
         LOG.debug("Exception when performing process batch in Azure Synapse runnable: ", var21);
         this.errorRecordHandler.onError(this.records, new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_10, new Object[]{var21.getMessage()}));
      }

      return null;
   }

   protected List normalizeColumns(List records, ColumnsNormalizer columnsNormalizer) {
      return columnsNormalizer.normalize(records);
   }

   protected ProcessBatchResult processBatch(List records, TableDef productionTableDef, RecordFormatter.Builder recordFormatterBuilder, Timer processingTimer) throws StageException {
      long t0 = this.timeNow();
      productionTableDef = this.handleDrift(productionTableDef, records);
      RecordFormatter formatter = recordFormatterBuilder.build(productionTableDef);
      records = formatter.format(records, this.errorRecordHandler);
      long t3 = this.timeNow();
      processingTimer.update(t3 - t0, TimeUnit.MILLISECONDS);
      return new ProcessBatchResult(productionTableDef, records);
   }

   private TableDef handleDrift(TableDef tableDef, List records) {
      if (this.driftDetectorBuilder != null) {
         long t1 = this.timeNow();
         List primaryKeys = null;
         if (this.cdcRecordConsolidator != null) {
            primaryKeys = this.cdcRecordConsolidator.getPrimaryKeys(tableDef.getTableName());
         }

         List newColumns = this.getNewColumns(tableDef, records);
         if (!newColumns.isEmpty()) {
            if (!this.tableConfigs.isDataDriftEnabled()) {
               throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_40, new Object[]{newColumns.stream().map(ColumnDef::getName).collect(Collectors.joining(","))});
            }

            tableDef = this.tableDefStore.addColumns(tableDef, newColumns, primaryKeys, (Record)records.get(0));
         }

         long t2 = this.timeNow();
         this.driftTimer.update(t2 - t1, TimeUnit.MILLISECONDS);
      }

      return tableDef;
   }

   public List getNewColumns(TableDef tableDef, List records) {
      DriftDetector driftDetector = this.driftDetectorBuilder.build(tableDef);
      return driftDetector.process(records).getNewColumns();
   }

   private long timeNow() {
      return System.currentTimeMillis();
   }

   // $FF: synthetic method
   AzureDataWarehouseRunnable(Target.Context x0, int x1, TableDef x2, List x3, GenericObjectPool x4, ColumnsNormalizer x5, RecordFormatter.Builder x6, LoadTrigger x7, StageFilePurger x8, DriftDetector.Builder x9, TableDefStore x10, TableConfig x11, ErrorRecordHandler x12, Timer x13, Timer x14, Timer x15, Timer x16, CdcRecordConsolidator x17, Object x18) {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8, x9, x10, x11, x12, x13, x14, x15, x16, x17);
   }

   public static class Builder {
      private Target.Context context;
      private TableDefStore tableDefStore;
      private ColumnsNormalizer columnsNormalizer;
      private DriftDetector.Builder driftDetectorBuilder;
      private RecordFormatter.Builder recordFormatterBuilder;
      private GenericObjectPool stageFileWriterPool;
      private LoadTrigger loadTrigger;
      private StageFilePurger stageFilePurger;
      private TableConfig tableConfigs;
      private CdcRecordConsolidator cdcRecordConsolidator;
      private ErrorRecordHandler errorRecordHandler;
      private Timer processingTimer;
      private Timer driftTimer;
      private Timer stagingTimer;
      private Timer triggerTimer;

      public Builder setContext(Target.Context context) {
         this.context = context;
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

      public Builder setDriftDetectorBuilder(DriftDetector.Builder driftDetectorBuilder) {
         this.driftDetectorBuilder = driftDetectorBuilder;
         return this;
      }

      public Builder setRecordFormatterBuilder(RecordFormatter.Builder recordFormatterBuilder) {
         this.recordFormatterBuilder = recordFormatterBuilder;
         return this;
      }

      public Builder setStageFileWriterPool(GenericObjectPool stageFileWriterPool) {
         this.stageFileWriterPool = stageFileWriterPool;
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

      public Builder setTableConfigs(TableConfig tableConfigs) {
         this.tableConfigs = tableConfigs;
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

      public Builder setCdcRecordConsolidator(CdcRecordConsolidator cdcRecordConsolidator) {
         this.cdcRecordConsolidator = cdcRecordConsolidator;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public AzureDataWarehouseRunnable build(int threadNumber, TableDef tableDef, List records) {
         Preconditions.checkState(this.context != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "context");
         Preconditions.checkState(threadNumber >= 0, "thread number cannot be < 0");
         Preconditions.checkState(tableDef != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "tableDef");
         Preconditions.checkState(records != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "records");
         Preconditions.checkState(this.stageFileWriterPool != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "stageFileWriterPool");
         Preconditions.checkState(this.columnsNormalizer != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "columnsNormalizer");
         Preconditions.checkState(this.recordFormatterBuilder != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "recordFormatterBuilder");
         Preconditions.checkState(this.loadTrigger != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "loadTrigger");
         Preconditions.checkState(this.stageFilePurger != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "stageFilePurger");
         Preconditions.checkState(this.tableDefStore != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "tableDefStore");
         Preconditions.checkState(this.tableConfigs != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "tableConfigs");
         Preconditions.checkState(this.errorRecordHandler != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "errorRecordHandler");
         Preconditions.checkState(this.processingTimer != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "processingTimer");
         Preconditions.checkState(this.stagingTimer != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "stagingTimer");
         Preconditions.checkState(this.triggerTimer != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "triggerTimer");
         Preconditions.checkState(this.driftDetectorBuilder != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "driftDetectorBuilder");
         Preconditions.checkState(this.driftTimer != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "driftTimer");
         return new AzureDataWarehouseRunnable(this.context, threadNumber, tableDef, records, this.stageFileWriterPool, this.columnsNormalizer, this.recordFormatterBuilder, this.loadTrigger, this.stageFilePurger, this.driftDetectorBuilder, this.tableDefStore, this.tableConfigs, this.errorRecordHandler, this.processingTimer, this.driftTimer, this.stagingTimer, this.triggerTimer, this.cdcRecordConsolidator);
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
