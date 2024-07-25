package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   GCS("GCS"),
   DATA_FORMAT("Data Format"),
   CREDENTIALS("Credentials"),
   ERROR_HANDLING("Error Handling"),
   POST_PROCESSING("Post Processing");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{GCS, DATA_FORMAT, CREDENTIALS, ERROR_HANDLING, POST_PROCESSING};
   }
}
