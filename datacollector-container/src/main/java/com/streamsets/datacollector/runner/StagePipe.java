package com.streamsets.datacollector.runner;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.event.json.CounterJson;
import com.streamsets.datacollector.event.json.HistogramJson;
import com.streamsets.datacollector.event.json.MeterJson;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StagePipe extends Pipe<StagePipe.Context> {
   private static final Logger LOG = LoggerFactory.getLogger(StagePipe.class);
   public static final String RUNTIME_STATS_GAUGE = "RuntimeStatsGauge";
   private Timer processingTimer;
   private Meter inputRecordsMeter;
   private Meter outputRecordsMeter;
   private Meter errorRecordsMeter;
   private Meter stageErrorMeter;
   private Counter inputRecordsCounter;
   private Counter outputRecordsCounter;
   private Counter errorRecordsCounter;
   private Counter stageErrorCounter;
   private Histogram inputRecordsHistogram;
   private Histogram outputRecordsHistogram;
   private Histogram errorRecordsHistogram;
   private Histogram stageErrorsHistogram;
   private Map outputRecordsPerLaneCounter;
   private Map outputRecordsPerLaneMeter;
   private Context context;
   private final String name;
   private final String rev;
   private final MetricRegistryJson metricRegistryJson;
   private final String stageInstanceName;
   private Map batchMetrics;
   FilterRecordBatch.Predicate[] predicates;

   @VisibleForTesting
   StagePipe(StageRuntime stage, List inputLanes, List outputLanes, List eventLanes) {
      this("myPipeline", "0", stage, inputLanes, outputLanes, eventLanes, null);
   }

   public StagePipe(String name, String rev, StageRuntime stage, List inputLanes, List outputLanes, List eventLanes, MetricRegistryJson metricRegistryJson) {
      super(stage, inputLanes, outputLanes, eventLanes);
      this.name = name;
      this.rev = rev;
      this.metricRegistryJson = metricRegistryJson;
      this.batchMetrics = new HashMap();
      this.stageInstanceName = stage.getConfiguration().getInstanceName();
   }

   public List init(Context pipeContext) throws StageException {
      List issues = this.getStage().init();
      MetricRegistry metrics = this.getStage().getContext().getMetrics();
      String metricsKey = "stage." + this.getStage().getConfiguration().getInstanceName();
      this.processingTimer = MetricsConfigurator.createStageTimer(metrics, metricsKey + ".batchProcessing", this.name, this.rev);
      this.inputRecordsMeter = MetricsConfigurator.createStageMeter(metrics, metricsKey + ".inputRecords", this.name, this.rev);
      this.outputRecordsMeter = MetricsConfigurator.createStageMeter(metrics, metricsKey + ".outputRecords", this.name, this.rev);
      this.errorRecordsMeter = MetricsConfigurator.createStageMeter(metrics, metricsKey + ".errorRecords", this.name, this.rev);
      this.stageErrorMeter = MetricsConfigurator.createStageMeter(metrics, metricsKey + ".stageErrors", this.name, this.rev);
      this.inputRecordsCounter = MetricsConfigurator.createStageCounter(metrics, metricsKey + ".inputRecords", this.name, this.rev);
      this.outputRecordsCounter = MetricsConfigurator.createStageCounter(metrics, metricsKey + ".outputRecords", this.name, this.rev);
      this.errorRecordsCounter = MetricsConfigurator.createStageCounter(metrics, metricsKey + ".errorRecords", this.name, this.rev);
      this.stageErrorCounter = MetricsConfigurator.createStageCounter(metrics, metricsKey + ".stageErrors", this.name, this.rev);
      this.inputRecordsHistogram = MetricsConfigurator.createStageHistogram5Min(metrics, metricsKey + ".inputRecords", this.name, this.rev);
      this.outputRecordsHistogram = MetricsConfigurator.createStageHistogram5Min(metrics, metricsKey + ".outputRecords", this.name, this.rev);
      this.errorRecordsHistogram = MetricsConfigurator.createStageHistogram5Min(metrics, metricsKey + ".errorRecords", this.name, this.rev);
      this.stageErrorsHistogram = MetricsConfigurator.createStageHistogram5Min(metrics, metricsKey + ".stageErrors", this.name, this.rev);
      if (this.metricRegistryJson != null) {
         MeterJson inputRecordsMeterJson = (MeterJson)this.metricRegistryJson.getMeters().get(metricsKey + ".inputRecords" + ".meter");
         this.inputRecordsMeter.mark(inputRecordsMeterJson.getCount());
         MeterJson outputRecordsMeterJson = (MeterJson)this.metricRegistryJson.getMeters().get(metricsKey + ".outputRecords" + ".meter");
         this.outputRecordsMeter.mark(outputRecordsMeterJson.getCount());
         MeterJson errorRecordsMeterJson = (MeterJson)this.metricRegistryJson.getMeters().get(metricsKey + ".errorRecords" + ".meter");
         this.errorRecordsMeter.mark(errorRecordsMeterJson.getCount());
         MeterJson stageErrorMeterJson = (MeterJson)this.metricRegistryJson.getMeters().get(metricsKey + ".stageErrors" + ".meter");
         this.stageErrorMeter.mark(stageErrorMeterJson.getCount());
         CounterJson inputRecordsCounterJson = (CounterJson)this.metricRegistryJson.getCounters().get(metricsKey + ".inputRecords" + ".counter");
         this.inputRecordsCounter.inc(inputRecordsCounterJson.getCount());
         CounterJson outputRecordsCounterJson = (CounterJson)this.metricRegistryJson.getCounters().get(metricsKey + ".outputRecords" + ".counter");
         this.outputRecordsCounter.inc(outputRecordsCounterJson.getCount());
         CounterJson errorRecordsCounterJson = (CounterJson)this.metricRegistryJson.getCounters().get(metricsKey + ".errorRecords" + ".counter");
         this.errorRecordsCounter.inc(errorRecordsCounterJson.getCount());
         CounterJson stageErrorCounterJson = (CounterJson)this.metricRegistryJson.getCounters().get(metricsKey + ".stageErrors" + ".counter");
         this.stageErrorCounter.inc(stageErrorCounterJson.getCount());
         HistogramJson metricHistrogramJson = (HistogramJson)this.metricRegistryJson.getHistograms().get(metricsKey + ".inputRecords" + ".histogramM5");
         this.inputRecordsHistogram.update(metricHistrogramJson.getCount());
         HistogramJson outputRecordsHistogramJson = (HistogramJson)this.metricRegistryJson.getHistograms().get(metricsKey + ".outputRecords" + ".histogramM5");
         this.outputRecordsHistogram.update(outputRecordsHistogramJson.getCount());
         HistogramJson errorRecordsHistogramJson = (HistogramJson)this.metricRegistryJson.getHistograms().get(metricsKey + ".errorRecords" + ".histogramM5");
         this.errorRecordsHistogram.update(errorRecordsHistogramJson.getCount());
         HistogramJson stageErrorsHistogramJson = (HistogramJson)this.metricRegistryJson.getHistograms().get(metricsKey + ".stageErrors" + ".histogramM5");
         this.stageErrorsHistogram.update(stageErrorsHistogramJson.getCount());
      }

      if (!this.getStage().getConfiguration().getOutputAndEventLanes().isEmpty()) {
         this.outputRecordsPerLaneCounter = new HashMap();
         this.outputRecordsPerLaneMeter = new HashMap();

         String lane;
         Meter outputRecordsMeter;
         for(Iterator var17 = this.getStage().getConfiguration().getOutputAndEventLanes().iterator(); var17.hasNext(); this.outputRecordsPerLaneMeter.put(lane, outputRecordsMeter)) {
            lane = (String)var17.next();
            Counter outputRecordsCounter = MetricsConfigurator.createStageCounter(metrics, metricsKey + ":" + lane + ".outputRecords", this.name, this.rev);
            if (this.metricRegistryJson != null) {
               CounterJson counterJson = (CounterJson)this.metricRegistryJson.getCounters().get(metricsKey + ":" + lane + ".outputRecords" + ".counter");
               outputRecordsCounter.inc(counterJson.getCount());
            }

            this.outputRecordsPerLaneCounter.put(lane, outputRecordsCounter);
            outputRecordsMeter = MetricsConfigurator.createStageMeter(metrics, metricsKey + ":" + lane + ".outputRecords", this.name, this.rev);
            if (this.metricRegistryJson != null) {
               MeterJson meterJson = (MeterJson)this.metricRegistryJson.getMeters().get(metricsKey + ":" + lane + ".outputRecords" + ".meter");
               outputRecordsMeter.mark(meterJson.getCount());
            }
         }
      }

      this.context = pipeContext;
      this.createRuntimeStatsGauge(metrics);
      this.predicates = new FilterRecordBatch.Predicate[2];
      this.predicates[0] = new RequiredFieldsPredicate(this.getStage().getRequiredFields());
      this.predicates[1] = new PreconditionsPredicate(this.getStage().getContext(), this.getStage().getPreconditions());
      return issues;
   }

   public void process(PipeBatch pipeBatch) throws StageException {
      this.context.getRuntimeStats().addToCurrentStages(this.stageInstanceName);
      BatchMakerImpl batchMaker = pipeBatch.startStage(this);
      BatchImpl batchImpl = pipeBatch.getBatch(this);
      ErrorSink errorSink = pipeBatch.getErrorSink();
      EventSink eventSink = pipeBatch.getEventSink();
      ProcessedSink processedSink = pipeBatch.getProcessedSink();
      SourceResponseSink sourceResponseSink = pipeBatch.getSourceResponseSink();
      String previousOffset = pipeBatch.getPreviousOffset();
      this.getStage().setSinks(errorSink, eventSink, processedSink, sourceResponseSink);
      Batch batch = new FilterRecordBatch(batchImpl, this.predicates, this.getStage().getContext());
      long start = System.currentTimeMillis();
      String newOffset = this.getStage().execute(previousOffset, pipeBatch.getBatchSize(), batch, batchMaker, errorSink, eventSink, processedSink, sourceResponseSink);
      if (this.isSource()) {
         pipeBatch.setNewOffset(newOffset);
      }

      this.batchMetrics = this.finishBatchAndCalculateMetrics(start, pipeBatch, batchMaker, batchImpl, errorSink, eventSink, newOffset);
   }

   protected Map finishBatchAndCalculateMetrics(long startTimeInStage, PipeBatch pipeBatch, BatchMakerImpl batchMaker, BatchImpl batchImpl, ErrorSink errorSink, EventSink eventSink, String newOffset) throws StageException {
      long processingTime = System.currentTimeMillis() - startTimeInStage;
      this.processingTimer.update(processingTime, TimeUnit.MILLISECONDS);
      int batchSize = batchImpl.getSize();
      this.inputRecordsCounter.inc((long)batchSize);
      this.inputRecordsMeter.mark((long)batchSize);
      this.inputRecordsHistogram.update(batchSize);
      int stageErrorRecordCount = errorSink.getErrorRecords(this.getStage().getInfo().getInstanceName()).size();
      this.errorRecordsCounter.inc((long)stageErrorRecordCount);
      this.errorRecordsMeter.mark((long)stageErrorRecordCount);
      this.errorRecordsHistogram.update(stageErrorRecordCount);
      int outputRecordsCount = batchMaker.getSize();
      if (this.isTargetOrExecutor()) {
         outputRecordsCount = batchSize - stageErrorRecordCount;
      }

      this.outputRecordsCounter.inc((long)outputRecordsCount);
      this.outputRecordsMeter.mark((long)outputRecordsCount);
      this.outputRecordsHistogram.update(outputRecordsCount);
      int stageErrorsCount = errorSink.getStageErrors(this.getStage().getInfo().getInstanceName()).size();
      this.increaseStageErrorMetrics(stageErrorsCount);
      Map outputRecordsPerLane = new HashMap();
      if (!this.getStage().getConfiguration().getOutputLanes().isEmpty()) {
         Iterator var16 = this.getStage().getConfiguration().getOutputLanes().iterator();

         while(var16.hasNext()) {
            String lane = (String)var16.next();
            int outputRecords = batchMaker.getSize(lane);
            outputRecordsPerLane.put(lane, outputRecords);
            ((Counter)this.outputRecordsPerLaneCounter.get(lane)).inc((long)outputRecords);
            ((Meter)this.outputRecordsPerLaneMeter.get(lane)).mark((long)outputRecords);
         }
      }

      if (!this.getStage().getConfiguration().getEventLanes().isEmpty()) {
         String lane = (String)this.getStage().getConfiguration().getEventLanes().get(0);
         int eventRecords = eventSink.getStageEvents(this.getStage().getInfo().getInstanceName()).size();
         outputRecordsPerLane.put(lane, eventRecords);
         ((Counter)this.outputRecordsPerLaneCounter.get(lane)).inc((long)eventRecords);
         ((Meter)this.outputRecordsPerLaneMeter.get(lane)).mark((long)eventRecords);
      }

      Map batchMetrics = new HashMap();
      batchMetrics.put("processingTime", processingTime);
      batchMetrics.put("inputRecords", batchSize);
      batchMetrics.put("errorRecords", stageErrorRecordCount);
      batchMetrics.put("outputRecords", outputRecordsCount);
      batchMetrics.put("stageError", stageErrorsCount);
      batchMetrics.put("outputRecordsPerLane", outputRecordsPerLane);
      pipeBatch.completeStage(batchMaker);
      if (this.isSource()) {
         if (outputRecordsCount > 0) {
            this.context.getRuntimeStats().setTimeOfLastReceivedRecord(System.currentTimeMillis());
         }

         this.context.getRuntimeStats().incBatchCount();
      }

      this.context.getRuntimeStats().removeFromCurrentStages(this.stageInstanceName);
      return batchMetrics;
   }

   protected void increaseStageErrorMetrics(int count) {
      this.stageErrorCounter.inc((long)count);
      this.stageErrorMeter.mark((long)count);
      this.stageErrorsHistogram.update(count);
   }

   public void destroy(PipeBatch pipeBatch) throws StageException {
      EventSink eventSink = pipeBatch.getEventSink();
      ErrorSink errorSink = pipeBatch.getErrorSink();
      ProcessedSink processedSink = pipeBatch.getProcessedSink();
      this.getStage().destroy(errorSink, eventSink, processedSink);
      pipeBatch.completeStage(this);
   }

   public Map getBatchMetrics() {
      return this.batchMetrics;
   }

   private Gauge createRuntimeStatsGauge(MetricRegistry metricRegistry) {
      Gauge runtimeStatsGauge = MetricsConfigurator.getGauge(metricRegistry, "RuntimeStatsGauge");
      if (runtimeStatsGauge == null) {
         runtimeStatsGauge = () -> {
            return this.context.getRuntimeStats();
         };

         try {
            MetricsConfigurator.createGauge(metricRegistry, "RuntimeStatsGauge", runtimeStatsGauge, this.name, this.rev);
         } catch (Exception var8) {
            StackTraceElement[] var4 = var8.getStackTrace();
            int var5 = var4.length;

            for(int var6 = 0; var6 < var5; ++var6) {
               StackTraceElement se = var4[var6];
               LOG.error(se.toString());
            }

            throw var8;
         }
      }

      return runtimeStatsGauge;
   }

   private boolean isSource() {
      return this.getStage().getDefinition().getType() == StageType.SOURCE;
   }

   private boolean isTargetOrExecutor() {
      return this.getStage().getDefinition().getType().isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR});
   }

   public interface Context extends Pipe.Context {
      RuntimeStats getRuntimeStats();
   }
}
