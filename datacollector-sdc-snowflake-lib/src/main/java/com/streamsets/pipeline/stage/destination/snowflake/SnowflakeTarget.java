package com.streamsets.pipeline.stage.destination.snowflake;

import com.codahale.metrics.Timer;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.util.concurrent.MoreExecutors;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeTargetConfigs;
import com.streamsets.pipeline.stage.destination.snowflake.runnable.SnowflakeRunnable;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.runnable.TableSplitterRunnable;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.utils.CdcRecordConsolidator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.RecordFilter;
import com.streamsets.stage.config.utils.RecordFormatter;
import com.streamsets.stage.config.utils.StageFileAccessorPooledObjectFactory;
import com.streamsets.stage.config.utils.TableSplitter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeTarget.class);
   private static final String PRE_PROCESSING_TIMER = "preprocessing.timer";
   private static final String FILTER_TIMER = "filter.timer";
   private static final String SPLITTER_TIMER = "splitter.timer";
   private static final String PROCESSING_TIMER = "processing.timer";
   private static final String DRIFT_TIMER = "drift.timer";
   private static final String STAGING_TIMER = "staging.timer";
   private static final String TRIGGER_TIMER = "trigger.timer";
   private final SnowflakeTargetConfigBean config;
   private TableDefStore tableDefStore;
   private RecordFilter recordFilter;
   private TableSplitter tableSplitter;
   private ColumnsNormalizer columnsNormalizer;
   private CdcRecordConsolidator cdcRecordConsolidator;
   private DriftDetector.Builder driftDetectorBuilder;
   private RecordFormatter.Builder recordFormatterBuilder;
   private StageFilePurger stageFilePurger;
   private LoadTrigger loadTrigger;
   private ExecutorService executorService;
   private ExecutorCompletionService snowflakeRunnableCompletionService;
   private ExecutorCompletionService tableSplitCompletionService;
   private TableSplitterRunnable.Builder tableSplitterRunnableBuilder;
   private GenericObjectPool stageFileAccessorPool;
   private Timer preProcessingTimer;
   private Timer filterTimer;
   private Timer splitterTimer;
   private Timer processingTimer;
   private Timer driftTimer;
   private Timer stagingTimer;
   private Timer triggerTimer;

   public SnowflakeTarget(SnowflakeTargetConfigBean config) {
      this.config = config;
   }

   protected List init() {
      List issues = super.init();
      issues.addAll(this.config.init((Target.Context)this.getContext()));
      if (issues.isEmpty()) {
         this.tableDefStore = this.config.getTableDefStore();
         this.recordFilter = this.config.getRecordFilter();
         this.tableSplitter = this.config.getTableSplitter();
         this.columnsNormalizer = this.config.getColumnsNormalizer();
         this.cdcRecordConsolidator = this.config.getCdcRecordConsolidator();
         this.driftDetectorBuilder = this.config.getDriftDetectorBuilder();
         this.recordFormatterBuilder = this.config.getRecordFormatterBuilder();
         this.loadTrigger = this.config.getLoadTrigger();
         this.stageFilePurger = this.config.getStageFilePurger();
         this.tableSplitterRunnableBuilder = TableSplitterRunnable.builder().setTableSplitter(this.tableSplitter);
         Target.Context context = (Target.Context)this.getContext();
         if (context.getRunnerId() == 0) {
            StringBuilder threadPrefixStringBuilder = new StringBuilder(((Target.Context)this.getContext()).getPipelineId());
            threadPrefixStringBuilder.append(" - ");
            threadPrefixStringBuilder.append(((Target.Context)this.getContext()).getStageInfo().getName());
            threadPrefixStringBuilder.append(" - ");
            threadPrefixStringBuilder.append("Snowflake Table Jdbc Runner - ");
            int numThreads = Math.max(context.getRunnerCount(), this.config.getNumThreads());
            if (numThreads == 1) {
               this.executorService = MoreExecutors.newDirectExecutorService();
            } else {
               this.executorService = new SafeScheduledExecutorService(numThreads, threadPrefixStringBuilder.toString());
            }

            context.getStageRunnerSharedMap().put("snowflakeTarget.executorService", this.executorService);
            GenericObjectPoolConfig stageFileAccessorPoolConfig = new GenericObjectPoolConfig();
            stageFileAccessorPoolConfig.setMinIdle(numThreads);
            stageFileAccessorPoolConfig.setMaxIdle(numThreads);
            stageFileAccessorPoolConfig.setMaxTotal(numThreads);
            SnowflakeTargetConfigBean var10005 = this.config;
            Objects.requireNonNull(var10005);
            this.stageFileAccessorPool = new GenericObjectPool(new StageFileAccessorPooledObjectFactory(var10005::createStageFileAccessor), stageFileAccessorPoolConfig);
            context.getStageRunnerSharedMap().put("snowflakeTarget.stageFileAccessorPool", this.stageFileAccessorPool);
         } else {
            this.executorService = (ExecutorService)context.getStageRunnerSharedMap().get("snowflakeTarget.executorService");
            this.stageFileAccessorPool = (GenericObjectPool)context.getStageRunnerSharedMap().get("snowflakeTarget.stageFileAccessorPool");
         }

         this.snowflakeRunnableCompletionService = new ExecutorCompletionService(this.executorService);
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
         if (this.driftDetectorBuilder != null) {
            ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("drift.timer", ((Target.Context)this.getContext()).createTimer("Drift"));
         }

         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("staging.timer", ((Target.Context)this.getContext()).createTimer("Staging"));
         ((Target.Context)this.getContext()).getStageRunnerSharedMap().put("trigger.timer", ((Target.Context)this.getContext()).createTimer("TriggerLoad"));
      }

      this.preProcessingTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("preprocessing.timer");
      this.filterTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("filter.timer");
      this.splitterTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("splitter.timer");
      this.processingTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("processing.timer");
      if (this.driftDetectorBuilder != null) {
         this.driftTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("drift.timer");
      }

      this.stagingTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("staging.timer");
      this.triggerTimer = (Timer)((Target.Context)this.getContext()).getStageRunnerSharedMap().get("trigger.timer");
   }

   public void destroy() {
      if (((Target.Context)this.getContext()).getRunnerId() == 0) {
         if (this.stageFileAccessorPool != null) {
            LOG.info("Destroying Stage File Accessor Pool");
            this.stageFileAccessorPool.close();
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

   protected Map preProcessBatch(Batch batch, RecordFilter recordFilter, SnowflakeTargetConfigs snowflakeConfigs, Timer preProcessingTimer) throws StageException {
      long t0 = this.timeNow();
      List filteredRecords = recordFilter.filter(batch.getRecords());
      long t1 = this.timeNow();
      this.filterTimer.update(t1 - t0, TimeUnit.MILLISECONDS);
      Object splittedRecords;
      if (snowflakeConfigs.isTableElVar()) {
         splittedRecords = this.splitRecords(filteredRecords);
      } else {
         splittedRecords = ImmutableMap.of(this.tableDefStore.get(snowflakeConfigs.getTableName()), filteredRecords);
      }

      long t2 = this.timeNow();
      this.splitterTimer.update(t2 - t1, TimeUnit.MILLISECONDS);
      preProcessingTimer.update(t2 - t0, TimeUnit.MILLISECONDS);
      return (Map)splittedRecords;
   }

   public void write(Batch batch) throws StageException {
      if (!Thread.currentThread().isInterrupted()) {
         Map splittedRecords = this.preProcessBatch(batch, this.recordFilter, this.config.getSnowflakeConfigs(), this.preProcessingTimer);
         if (!Thread.currentThread().isInterrupted()) {
            List allFutures = new LinkedList();
            int index = 0;
            int submitsCount = 0;
            SnowflakeRunnable.Builder builder = SnowflakeRunnable.builder();
            builder.setContext((Target.Context)this.getContext()).setTableDefStore(this.tableDefStore).setColumnsNormalizer(this.columnsNormalizer).setCdcRecordConsolidator(this.cdcRecordConsolidator).setDriftDetectorBuilder(this.driftDetectorBuilder).setRecordFormatterBuilder(this.recordFormatterBuilder).setStageFileAccessorPool(this.stageFileAccessorPool).setLoadTrigger(this.loadTrigger).setStageFilePurger(this.stageFilePurger).setProcessingTimer(this.processingTimer).setDriftTimer(this.driftTimer).setStagingTimer(this.stagingTimer).setTriggerTimer(this.triggerTimer);

            for(Iterator var7 = splittedRecords.entrySet().iterator(); var7.hasNext(); ++submitsCount) {
               Map.Entry entry = (Map.Entry)var7.next();
               if (Thread.currentThread().isInterrupted()) {
                  break;
               }

               TableDef key = (TableDef)entry.getKey();
               List value = (List)entry.getValue();
               builder.setContext((Target.Context)this.getContext()).setThreadNumber(index).setErrorRecordHandler(new DefaultErrorRecordHandler((Target.Context)this.getContext())).setTableDef(key).setRecords(value);
               SnowflakeRunnable snowFlakeRunnable = builder.build();
               ++index;
               allFutures.add(this.snowflakeRunnableCompletionService.submit(snowFlakeRunnable));
            }

            for(int i = 0; i < submitsCount; ++i) {
               try {
                  this.snowflakeRunnableCompletionService.take().get();
               } catch (ExecutionException var12) {
                  if (var12.getCause() instanceof StageException) {
                     throw (StageException)var12.getCause();
                  }

                  LOG.error("ExecutionException when attempting to wait for all Snowflake runnables to complete, after context was stopped: {}", ErrorInformationRetriever.retrieveErrorCause(var12), var12);
               } catch (InterruptedException var13) {
                  LOG.error("InterruptedException when attempting to wait for all Snowflake runnables to complete, after context was stopped: {}", ErrorInformationRetriever.retrieveErrorCause(var13), var13);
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
         this.tableSplitterRunnableBuilder.setRecordsToSplit(recordSubList);
         tableSplitterFutures.add(this.tableSplitCompletionService.submit(this.tableSplitterRunnableBuilder.build()));
      }

      this.tableSplitterRunnableBuilder.setRecordsToSplit(null);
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

            LOG.error("ExecutionException when attempting to wait for all Table Splitter runnables to complete, after context was stopped: {}", ErrorInformationRetriever.retrieveErrorCause(var10), var10);
         } catch (InterruptedException var11) {
            LOG.error("InterruptedException when attempting to wait for all Table Splitter runnables to complete, after context was stopped: {}", ErrorInformationRetriever.retrieveErrorCause(var11), var11);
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
         if (!penultimateList.isEmpty() && lastList.size() / penultimateList.size() * 100 < 20) {
            List newPenultimateList = new ArrayList(penultimateList);
            newPenultimateList.addAll(lastList);
            recordsSubLists.remove(lastListIndex);
            recordsSubLists.remove(penultimateListIndex);
            recordsSubLists.add(newPenultimateList);
         }
      }

   }
}
