package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.Label;

public enum ResponseAction implements Label {
   RETRY_LINEAR_BACKOFF("Retry with linear backoff"),
   RETRY_EXPONENTIAL_BACKOFF("Retry with exponential backoff"),
   RETRY_IMMEDIATELY("Retry immediately"),
   STAGE_ERROR("Cause the stage to fail"),
   ERROR_RECORD("Generate Errors");

   private final String label;

   private ResponseAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ResponseAction[] $values() {
      return new ResponseAction[]{RETRY_LINEAR_BACKOFF, RETRY_EXPONENTIAL_BACKOFF, RETRY_IMMEDIATELY, STAGE_ERROR, ERROR_RECORD};
   }
}
