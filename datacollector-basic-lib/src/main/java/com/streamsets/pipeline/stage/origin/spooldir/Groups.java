package com.streamsets.pipeline.stage.origin.spooldir;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FILES("Files"),
   POST_PROCESSING("Post Processing"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FILES, POST_PROCESSING, DATA_FORMAT};
   }
}
