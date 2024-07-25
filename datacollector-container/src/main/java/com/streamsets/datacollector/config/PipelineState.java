package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import java.io.Serializable;

@GenerateResourceBundle
public enum PipelineState implements Label, Serializable {
   RUNNING("Running"),
   START_ERROR("Start Error"),
   RUN_ERROR("Run Error"),
   RUNNING_ERROR("Running Error"),
   STOPPED("Stopped"),
   FINISHED("Finished"),
   DISCONNECTED("Disconnected"),
   CONNECTING("Connecting"),
   STOP_ERROR("Stop Error");

   private final String label;

   private PipelineState(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PipelineState[] $values() {
      return new PipelineState[]{RUNNING, START_ERROR, RUN_ERROR, RUNNING_ERROR, STOPPED, FINISHED, DISCONNECTED, CONNECTING, STOP_ERROR};
   }
}
