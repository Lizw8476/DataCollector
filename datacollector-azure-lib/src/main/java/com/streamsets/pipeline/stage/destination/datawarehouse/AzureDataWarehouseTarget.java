package com.streamsets.pipeline.stage.destination.datawarehouse;

import com.codahale.metrics.Timer;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.util.concurrent.MoreExecutors;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFilePurger;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFileWriterPooledObjectFactory;
import com.streamsets.pipeline.lib.datawarehouse.drift.DriftDetector;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.record.RecordFilter;
import com.streamsets.pipeline.lib.datawarehouse.record.RecordFormatter;
import com.streamsets.pipeline.lib.datawarehouse.sql.LoadTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnsNormalizer;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.splitter.TableSplitter;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.splitter.TableSplitterRunnable;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.TableDefStore;
import com.streamsets.pipeline.lib.datawarehouse.utils.CdcRecordConsolidator;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseTargetConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureDataWarehouseTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(AzureDataWarehouseTarget.class);
   private static final String PRE_PROCESSING_TIMER = "preprocessing.timer";
   private static final String FILTER_TIMER = "filter.timer";
   private static final String SPLITTER_TIMER = "splitter.timer";
   private static final String PROCESSING_TIMER = "processing.timer";
   private static final String DRIFT_TIMER = "drift.timer";
   private static final String STAGING_TIMER = "staging.timer";
   private static final String TRIGGER_TIMER = "trigger.timer";
   private final AzureDataWarehouseTargetConfig config;
   private TableDefStore tableDefStore;
   private RecordFilter recordFilter;
   private ColumnsNormalizer columnsNormalizer;
   private DriftDetector.Builder driftDetectorBuilder;
   private RecordFormatter.Builder recordFormatterBuilder;
   private StageFilePurger stageFilePurger;
   private LoadTrigger loadTrigger;
   private CdcRecordConsolidator cdcRecordConsolidator;
   private TableSplitterRunnable.Builder tableSplitterRunnableBuilder;
   private ExecutorService executorService;
   private ExecutorCompletionService dataWarehouseRunnableCompletionService;
   private ExecutorCompletionService tableSplitCompletionService;
   private GenericObjectPool stageFileWriterPool;
   private ErrorRecordHandler errorRecordHandler;
   private Timer preProcessingTimer;
   private Timer filterTimer;
   private Timer splitterTimer;
   private Timer processingTimer;
   private Timer driftTimer;
   private Timer stagingTimer;
   private Timer triggerTimer;

   public AzureDataWarehouseTarget(AzureDataWarehouseTargetConfig config) {
      this.config = config;
   }

   protected List init() {
      List issues = super.init();
      issues.addAll(this.config.init((Target.Context)this.getContext()));
      if (issues.isEmpty()) {
         this.tableDefStore = this.config.getTableDefStore();
         this.recordFilter = this.config.getRecordFilter();
         this.columnsNormalizer = this.config.getColumnsNormalizer();
         this.driftDetectorBuilder = this.config.getDriftDetectorBuilder();
         this.recordFormatterBuilder = this.config.getRecordFormatterBuilder();
         this.loadTrigger = this.config.getLoadTrigger();
         this.stageFilePurger = this.config.getStageFilePurger();
         this.cdcRecordConsolidator = this.config.getCdcRecordConsolidator();
         TableSplitter tableSplitter = this.config.getTableSplitter();
         this.tableSplitterRunnableBuilder = TableSplitterRunnable.builder().setTableSplitter(tableSplitter);
         Target.Context context = (Target.Context)this.getContext();
         if (context.getRunnerId() == 0) {
            StringBuilder threadPrefixStringBuilder = new StringBuilder(((Target.Context)this.getContext()).getPipelineId());
            threadPrefixStringBuilder.append(" - ");
            threadPrefixStringBuilder.append(((Target.Context)this.getContext()).getStageInfo().getName());
            threadPrefixStringBuilder.append(" - ");
            threadPrefixStringBuilder.append("Data Warehouse Table Jdbc Runner - ");
            int numThreads = Math.max(context.getRunnerCount(), this.config.getNumThreads());
            if (numThreads == 1) {
               this.executorService = MoreExecutors.newDirectExecutorService();
            } else {
               this.executorService = new SafeScheduledExecutorService(numThreads, threadPrefixStringBuilder.toString());
            }

            context.getStageRunnerSharedMap().put("dataWarehouseTarget.executorService", this.executorService);
            GenericObjectPoolConfig stageFileWriterPoolConfig = new GenericObjectPoolConfig();
            stageFileWriterPoolConfig.setMinIdle(numThreads);
            stageFileWriterPoolConfig.setMaxIdle(numThreads);
            stageFileWriterPoolConfig.setMaxTotal(numThreads);
            this.stageFileWriterPool = new GenericObjectPool(new StageFileWriterPooledObjectFactory(this.config), stageFileWriterPoolConfig);
            context.getStageRunnerSharedMap().put("dataWarehouseTarget.stageFileWriterPool", this.stageFileWriterPool);
         } else {
            this.executorService = (ExecutorService)context.getStageRunnerSharedMap().get("dataWarehouseTarget.executorService");
            this.stageFileWriterPool = (GenericObjectPool)context.getStageRunnerSharedMap().get("dataWarehouseTarget.stageFileWriterPool");
         }

         this.errorRecordHandler = new DefaultErrorRecordHandler(context);
         this.dataWarehouseRunnableCompletionService = new ExecutorCompletionService(this.executorService);
         this.tableSplitCompletionService = new ExecutorCompletionService(this.executorService);
      }

      if (issues.isEmpty()) {
         this.prepareCustomMetrics();
      }

      return issues;
   }

   protected void prepareCustomMetrics() {
      if (((Target.Context)this.getContext()).getRunnerId() == 0) {
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("preprocessing.timer", ((Target.Context)this.getContext()).createTimer("PreProcessing"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("filter.timer", ((Target.Context)this.getContext()).createTimer("filter"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("splitter.timer", ((Target.Context)this.getContext()).createTimer("splitter"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("processing.timer", ((Target.Context)this.getContext()).createTimer("Processing"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("drift.timer", ((Target.Context)this.getContext()).createTimer("Drift"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("staging.timer", ((Target.Context)this.getContext()).createTimer("Staging"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("trigger.timer", ((Target.Context)this.getContext()).createTimer("TriggerLoad"));
      }

      this.preProcessingTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("preprocessing.timer");
      this.filterTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("filter.timer");
      this.splitterTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("splitter.timer");
      this.processingTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("processing.timer");
      this.driftTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("drift.timer");
      this.stagingTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("staging.timer");
      this.triggerTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("trigger.timer");
   }

   public void destroy() {
      if (((Target.Context)this.getContext()).getRunnerId() == 0) {
         if (this.stageFileWriterPool != null) {
            LOG.info("Destroying Stage File Writer Pool");
            this.stageFileWriterPool.close();
         }

         if (this.executorService != null) {
            LOG.info("Shutting down executor service");
            this.executorService.shutdownNow();
         }
      }

      this.config.destroy();
      super.destroy();
   }

   protected long timeNow() {
      return System.currentTimeMillis();
   }

   protected Map preProcessBatch(Batch batch, RecordFilter recordFilter, Timer preProcessingTimer) {
      long t0 = this.timeNow();
      List filteredRecords = recordFilter.filter(batch.getRecords());
      long t1 = this.timeNow();
      this.filterTimer.update(t1 - t0, TimeUnit.MILLISECONDS);
      Object splittedRecords;
      if (!this.config.dataWarehouseConfig.tableConfig.isTableElVar() && !this.config.dataWarehouseConfig.tableConfig.isSchemaElVar()) {
         splittedRecords = ImmutableMap.of(this.tableDefStore.get(this.config.dataWarehouseConfig.tableConfig.getTableReference()), filteredRecords);
      } else {
         LOG.debug("Resolving schema and table names");
         splittedRecords = this.splitRecords(filteredRecords);
      }

      long t2 = this.timeNow();
      this.splitterTimer.update(t2 - t1, TimeUnit.MILLISECONDS);
      preProcessingTimer.update(t2 - t0, TimeUnit.MILLISECONDS);
      return (Map)splittedRecords;
   }

   public void write(Batch batch) throws StageException {
      if (!Thread.currentThread().isInterrupted()) {
         Map splittedRecords = this.preProcessBatch(batch, this.recordFilter, this.preProcessingTimer);
         if (!Thread.currentThread().isInterrupted()) {
            List allFutures = new LinkedList();
            int index = 0;
            int submitsCount = 0;
            AzureDataWarehouseRunnable.Builder builder = AzureDataWarehouseRunnable.builder();
            builder.setContext((Target.Context)this.getContext()).setTableDefStore(this.tableDefStore).setColumnsNormalizer(this.columnsNormalizer).setDriftDetectorBuilder(this.driftDetectorBuilder).setRecordFormatterBuilder(this.recordFormatterBuilder).setStageFileWriterPool(this.stageFileWriterPool).setLoadTrigger(this.loadTrigger).setStageFilePurger(this.stageFilePurger).setTableConfigs(this.config.dataWarehouseConfig.tableConfig).setErrorRecordHandler(this.errorRecordHandler).setProcessingTimer(this.processingTimer).setDriftTimer(this.driftTimer).setStagingTimer(this.stagingTimer).setTriggerTimer(this.triggerTimer).setCdcRecordConsolidator(this.cdcRecordConsolidator);

            for(Iterator var7 = splittedRecords.entrySet().iterator(); var7.hasNext(); ++submitsCount) {
               Map.Entry entry = (Map.Entry)var7.next();
               if (Thread.currentThread().isInterrupted()) {
                  break;
               }

               TableDef key = (TableDef)entry.getKey();
               List value = (List)entry.getValue();
               builder.setContext((Target.Context)this.getContext());
               AzureDataWarehouseRunnable dataWarehouseRunnable = builder.build(index, key, value);
               ++index;
               allFutures.add(this.dataWarehouseRunnableCompletionService.submit(dataWarehouseRunnable));
            }

            for(int i = 0; i < submitsCount; ++i) {
               try {
                  this.dataWarehouseRunnableCompletionService.take().get();
               } catch (ExecutionException var12) {
                  if (var12.getCause() instanceof StageException) {
                     throw (StageException)var12.getCause();
                  }

                  LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_11.getMessage(), var12.getMessage(), var12);
               } catch (InterruptedException var13) {
                  LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_11.getMessage(), var13.getMessage(), var13);
                  this.cancelTasks(allFutures);
                  Thread.currentThread().interrupt();
                  break;
               }
            }
         }
      }

   }

   private void cancelTasks(List futures) {
      futures.stream().filter((future) -> {
         return !future.isCancelled();
      }).forEach((future) -> {
         future.cancel(true);
      });
   }

   private Map splitRecords(List filteredRecords) throws StageException {
      int numThreads = this.config.getNumThreads();
      List unmodifiableRecordsSubLists = Lists.partition(filteredRecords, Math.max(1, filteredRecords != null && numThreads > 0 ? filteredRecords.size() / numThreads : numThreads));
      Object recordsSubLists;
      if (unmodifiableRecordsSubLists.isEmpty()) {
         recordsSubLists = Collections.emptyList();
      } else {
         recordsSubLists = new ArrayList(unmodifiableRecordsSubLists);
         if (numThreads > 0 && filteredRecords.size() % numThreads != 0) {
            this.mergeLastListWithPreviousListIfNeeded((List)recordsSubLists);
         }
      }

      int submitsCount = 0;
      List tableSplitterFutures = new ArrayList();

      for(Iterator var8 = ((List)recordsSubLists).iterator(); var8.hasNext(); ++submitsCount) {
         List recordSubList = (List)var8.next();
         tableSplitterFutures.add(this.tableSplitCompletionService.submit(this.tableSplitterRunnableBuilder.build(recordSubList)));
      }

      Map splittedRecords = new HashMap();

      for(int i = 0; i < submitsCount; ++i) {
         try {
            Map partialSplittedRecordsMap = (Map)this.tableSplitCompletionService.take().get();
            partialSplittedRecordsMap.forEach((tableDef, partialSplittedRecordsList) -> {
               splittedRecords.merge(tableDef, partialSplittedRecordsList, (list1, list2) -> {
                  list1.addAll(list2);
                  return list1;
               });
            });
         } catch (ExecutionException var10) {
            if (var10.getCause() instanceof StageException) {
               throw (StageException)var10.getCause();
            }

            LOG.error("ExecutionException when attempting to wait for all Table Splitter runnables to complete, after context was stopped: {}", var10.getMessage(), var10);
         } catch (InterruptedException var11) {
            LOG.error("InterruptedException when attempting to wait for all Table Splitter runnables to complete, after context was stopped: {}", var11.getMessage(), var11);
            this.cancelTasks(tableSplitterFutures);
            Thread.currentThread().interrupt();
            break;
         }
      }

      return splittedRecords;
   }

   private void mergeLastListWithPreviousListIfNeeded(List recordsSubLists) {
      if (recordsSubLists.size() >= 2) {
         int lastListIndex = recordsSubLists.size() - 1;
         int penultimateListIndex = recordsSubLists.size() - 2;
         List lastList = (List)recordsSubLists.get(lastListIndex);
         List penultimateList = (List)recordsSubLists.get(penultimateListIndex);
         if (penultimateList.size() > 0 && lastList.size() / penultimateList.size() * 100 < 20) {
            List newPenultimateList = new ArrayList(penultimateList);
            newPenultimateList.addAll(lastList);
            recordsSubLists.remove(lastListIndex);
            recordsSubLists.remove(penultimateListIndex);
            recordsSubLists.add(newPenultimateList);
         }
      }

   }
}
