package com.streamsets.pipeline.stage.origin.client;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   AZURE("Azure"),
   FILE_CONFIG("File Configuration"),
   POST_PROCESSING("Post Processing"),
   ERROR_HANDLING("Error Handling");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{AZURE, FILE_CONFIG, POST_PROCESSING, ERROR_HANDLING};
   }
}
