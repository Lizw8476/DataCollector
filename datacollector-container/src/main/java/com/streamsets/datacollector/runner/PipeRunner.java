package com.streamsets.datacollector.runner;

import com.codahale.metrics.MetricRegistry;
import com.google.common.base.Throwables;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.OffsetCommitTrigger;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class PipeRunner {
   private static final Logger LOG = LoggerFactory.getLogger(PipeRunner.class);
   public static final String METRIC_BATCH_COUNT = "batchCount";
   public static final String METRIC_OFFSET_KEY = "offsetKey";
   public static final String METRIC_OFFSET_VALUE = "offsetValue";
   public static final String METRIC_CURRENT_STAGE = "currentStage";
   public static final String METRIC_BATCH_START_TIME = "batchStartTime";
   public static final String METRIC_STAGE_START_TIME = "stageStartTime";
   public static final String METRIC_STATE = "state";
   public static final String IDLE = "IDLE";
   private final int runnerId;
   private final List<Pipe> pipes;
   private final Map runtimeMetricGauge;

   public PipeRunner(String pipelineName, String pipelineRev, int runnerId, MetricRegistry metricRegistry, List pipes) {
      this.runnerId = runnerId;
      this.pipes = ImmutableList.copyOf(pipes);
      this.runtimeMetricGauge = (Map)MetricsConfigurator.createStageGauge(metricRegistry, "runner." + runnerId, null, pipelineName, pipelineRev).getValue();
      this.runtimeMetricGauge.put("batchCount", 0L);
      this.resetBatchSpecificMetrics();
   }

   public Pipe get(int i) {
      return (Pipe)this.pipes.get(i);
   }

   public int getRunnerId() {
      return this.runnerId;
   }

   public int size() {
      return this.pipes.size();
   }

   public List<Pipe> getPipes() {
      return this.pipes;
   }

   public void executeBatch(String offsetKey, String offsetValue, long batchStartTime, ThrowingConsumer<Pipe> consumer) throws PipelineRuntimeException, StageException {
      this.runtimeMetricGauge.put("state", "Processing Batch");
      this.runtimeMetricGauge.put("batchStartTime", batchStartTime);
      this.runtimeMetricGauge.put("offsetKey", Optional.ofNullable(offsetKey).orElse(""));
      this.runtimeMetricGauge.put("offsetValue", Optional.ofNullable(offsetValue).orElse(""));
      this.forEachInternal(consumer);
      this.runtimeMetricGauge.computeIfPresent("batchCount", (key, value) -> {
         return (Long)value + 1L;
      });
   }

   private void forEachInternal(ThrowingConsumer<Pipe> consumer) throws PipelineRuntimeException {
      MDC.put("s-runner", String.valueOf(this.runnerId));

      try {
         for(Pipe p : pipes) {
            String instanceName = p.getStage().getInfo().getInstanceName();
            this.runtimeMetricGauge.put("stageStartTime", System.currentTimeMillis());
            this.runtimeMetricGauge.put("currentStage", instanceName);
            MDC.put("s-stage", instanceName);
            if (p instanceof StagePipe) {
               this.runtimeMetricGauge.put("stageStartTime", System.currentTimeMillis());
            }
            acceptConsumer(consumer, p);
         }
      } finally {
         this.resetBatchSpecificMetrics();
         MDC.put("s-runner", "");
         MDC.put("s-stage", "");
      }

   }

   private void resetBatchSpecificMetrics() {
      this.runtimeMetricGauge.put("currentStage", "IDLE");
      this.runtimeMetricGauge.put("state", "");
      this.runtimeMetricGauge.put("offsetKey", "");
      this.runtimeMetricGauge.put("offsetValue", "");
      this.runtimeMetricGauge.put("batchStartTime", 0L);
   }

   public void forEach(String reportedState, ThrowingConsumer<Pipe> consumer) {
      this.runtimeMetricGauge.put("state", reportedState);
      this.runtimeMetricGauge.put("batchStartTime", System.currentTimeMillis());

      try {
         this.forEachInternal(consumer);
      } catch (StageException | PipelineException var4) {
         throw new RuntimeException(var4);
      }
   }

   public OffsetCommitTrigger getOffsetCommitTrigger() {
      Iterator var1 = this.pipes.iterator();

      Stage stage;
      do {
         if (!var1.hasNext()) {
            return null;
         }

         Pipe pipe = (Pipe)var1.next();
         stage = pipe.getStage().getStage();
      } while(!(stage instanceof Target) || !(stage instanceof OffsetCommitTrigger));

      return (OffsetCommitTrigger)stage;
   }

   private void acceptConsumer(ThrowingConsumer consumer, Pipe p) throws PipelineRuntimeException, StageException {
      try {
         consumer.accept(p);
      } catch (Throwable var5) {
         String instanceName = p.getStage().getInfo().getInstanceName();
         LOG.error("Failed executing stage '{}': {}", new Object[]{instanceName, var5.toString(), var5});
         Throwables.propagateIfInstanceOf(var5, PipelineRuntimeException.class);
         Throwables.propagateIfInstanceOf(var5, StageException.class);
         Throwables.propagate(var5);
      }

   }

   @FunctionalInterface
   public interface ThrowingConsumer<T> {
      void accept(T var1) throws PipelineRuntimeException, StageException;
   }
}
