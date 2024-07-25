package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   S3("Amazon S3"),
   SSE("SSE"),
   ERROR_HANDLING("Error Handling"),
   POST_PROCESSING("Post Processing"),
   ADVANCED("Advanced");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{S3, SSE, ERROR_HANDLING, POST_PROCESSING, ADVANCED};
   }
}
