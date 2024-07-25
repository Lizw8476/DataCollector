package com.streamsets.datacollector.runner;

import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.runner.production.ReportErrorDelegate;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.List;
import java.util.Map;
import org.slf4j.MDC;

public class SourcePipe extends StagePipe implements ReportErrorDelegate {
   private final StatsCollector statsCollector;
   private ReportErrorDelegate reportErrorDelegate;

   public SourcePipe(String name, String rev, StageRuntime stage, List inputLanes, List outputLanes, List eventLanes, StatsCollector statsCollector, MetricRegistryJson metricRegistryJson) {
      super(name, rev, stage, inputLanes, outputLanes, eventLanes, metricRegistryJson);
      this.statsCollector = statsCollector;
   }

   public void process(Map offsets, int batchSize, ReportErrorDelegate reportErrorDelegate) throws StageException, PipelineRuntimeException {
      this.reportErrorDelegate = reportErrorDelegate;
      this.getStage().setReportErrorDelegate(this);

      try {
         MDC.put("s-stage", this.getStage().getInfo().getInstanceName());
         this.getStage().execute(offsets, batchSize);
      } finally {
         MDC.put("s-stage", "");
      }

   }

   public void prepareBatchContext(BatchContextImpl batchContext) {
      PipeBatch pipeBatch = batchContext.getPipeBatch();
      BatchMakerImpl batchMaker = pipeBatch.startStage(this);
      batchContext.setBatchMaker(batchMaker);
      batchContext.setOriginStageName(this.getStage().getInfo().getInstanceName(), this.getStage().getInfo().getLabel());
   }

   public Map finishBatchContext(BatchContextImpl batchContext) throws StageException {
      return this.finishBatchAndCalculateMetrics(batchContext.getStartTime(), batchContext.getPipeBatch(), (BatchMakerImpl)batchContext.getBatchMaker(), batchContext.getPipeBatch().getBatch(this), batchContext.getPipeBatch().getErrorSink(), batchContext.getPipeBatch().getEventSink(), null);
   }

   protected Map finishBatchAndCalculateMetrics(long startTimeInStage, PipeBatch pipeBatch, BatchMakerImpl batchMaker, BatchImpl batchImpl, ErrorSink errorSink, EventSink eventSink, String newOffset) throws StageException {
      this.statsCollector.incrementRecordCount((long)batchMaker.getSize());
      return super.finishBatchAndCalculateMetrics(startTimeInStage, pipeBatch, batchMaker, batchImpl, errorSink, eventSink, newOffset);
   }

   public void reportError(String stage, ErrorMessage errorMessage) {
      this.increaseStageErrorMetrics(1);
      this.reportErrorDelegate.reportError(stage, errorMessage);
   }
}
