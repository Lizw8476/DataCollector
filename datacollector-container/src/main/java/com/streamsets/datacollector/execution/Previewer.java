package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.util.PipelineException;
import java.util.EventListener;
import java.util.List;
import java.util.Map;
import javax.ws.rs.core.MultivaluedMap;

public interface Previewer {
   String getId();

   String getName();

   String getRev();

   Pipeline getRawPipeline() throws PipelineException;

   Map<String, ConnectionConfiguration> getConnections();

   List<PipelineStartEvent.InterceptorConfiguration> getInterceptorConfs();

   void validateConfigs(long var1) throws PipelineException;

   RawPreview getRawSource(int var1, MultivaluedMap<String, String> var2) throws PipelineException;

   // Start preview
   void start(
           int batches,
           int batchSize,
           boolean skipTargets,
           boolean skipLifecycleEvents,
           String stopStage,
           List<StageOutput> stagesOverride,
           long timeoutMillis,
           boolean testOrigin
   ) throws PipelineException;

   void stop();

   boolean waitForCompletion(long var1) throws PipelineException;

   PreviewStatus getStatus();

   PreviewOutput getOutput();

   default Map<String, Object> getAttributes() {
      return null;
   }

   default Map<String, Object> updateCallbackInfo(CallbackInfo callbackInfo) {
      return null;
   }

   default void addStateEventListener(StateEventListener listener) {
   }

   public interface StateEventListener extends EventListener {
      void onPreviewerStateChange(PreviewStatus var1, PreviewStatus var2);
   }
}
