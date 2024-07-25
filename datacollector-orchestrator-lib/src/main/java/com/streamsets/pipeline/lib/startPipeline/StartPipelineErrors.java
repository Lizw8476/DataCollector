package com.streamsets.pipeline.lib.startPipeline;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum StartPipelineErrors implements ErrorCode {
   START_PIPELINE_01("Failed to connect to execution engine: {}"),
   START_PIPELINE_02("Pipeline ID {} does not exist in execution engine: {}"),
   START_PIPELINE_03("Configuration value is required for pipeline ID, at index: {}"),
   START_PIPELINE_04("Failed to start pipeline: {}"),
   START_PIPELINE_05("Failed to fetch a unique pipeline from the given pipeline name: {}, found {} entries"),
   START_PIPELINE_06("Failed to fetch pipeline status: {}");

   private final String msg;

   private StartPipelineErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static StartPipelineErrors[] $values() {
      return new StartPipelineErrors[]{START_PIPELINE_01, START_PIPELINE_02, START_PIPELINE_03, START_PIPELINE_04, START_PIPELINE_05, START_PIPELINE_06};
   }
}
