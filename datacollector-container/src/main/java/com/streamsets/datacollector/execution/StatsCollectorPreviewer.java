package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.PipelineException;
import java.util.List;
import java.util.Map;
import javax.ws.rs.core.MultivaluedMap;

public class StatsCollectorPreviewer implements Previewer {
   private final Previewer previewer;
   private final StatsCollector statsCollector;

   public StatsCollectorPreviewer(Previewer previewer, StatsCollector statsCollector) {
      this.previewer = previewer;
      this.statsCollector = statsCollector;
   }

   public String getId() {
      return this.previewer.getId();
   }

   public String getName() {
      return this.previewer.getName();
   }

   public String getRev() {
      return this.previewer.getRev();
   }

   public Pipeline getRawPipeline() throws PipelineException {
      return this.previewer.getRawPipeline();
   }

   public Map getConnections() {
      return this.previewer.getConnections();
   }

   public List getInterceptorConfs() {
      return this.previewer.getInterceptorConfs();
   }

   public void validateConfigs(long timeoutMillis) throws PipelineException {
      this.previewer.validateConfigs(timeoutMillis);
   }

   public RawPreview getRawSource(int maxLength, MultivaluedMap previewParams) throws PipelineException {
      return this.previewer.getRawSource(maxLength, previewParams);
   }

   public void start(int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, List stagesOverride, long timeoutMillis, boolean testOrigin) throws PipelineException {
      this.statsCollector.previewPipeline(this.getName());
      this.previewer.start(batches, batchSize, skipTargets, skipLifecycleEvents, stopStage, stagesOverride, timeoutMillis, testOrigin);
   }

   public void stop() {
      this.previewer.stop();
   }

   public boolean waitForCompletion(long timeoutMillis) throws PipelineException {
      return this.previewer.waitForCompletion(timeoutMillis);
   }

   public PreviewStatus getStatus() {
      return this.previewer.getStatus();
   }

   public PreviewOutput getOutput() {
      return this.previewer.getOutput();
   }

   public Map getAttributes() {
      return this.previewer.getAttributes();
   }

   public Map updateCallbackInfo(CallbackInfo callbackInfo) {
      return this.previewer.updateCallbackInfo(callbackInfo);
   }

   public void addStateEventListener(Previewer.StateEventListener listener) {
      this.previewer.addStateEventListener(listener);
   }
}
