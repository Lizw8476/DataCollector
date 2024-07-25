package com.streamsets.pipeline.stage.processor.dedup;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OutputStreams implements Label {
   UNIQUE("Unique Records"),
   DUPLICATE("Duplicate Records");

   private final String label;

   private OutputStreams(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OutputStreams[] $values() {
      return new OutputStreams[]{UNIQUE, DUPLICATE};
   }
}
