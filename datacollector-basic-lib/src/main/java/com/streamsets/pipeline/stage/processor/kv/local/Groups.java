package com.streamsets.pipeline.stage.processor.kv.local;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   LOOKUP("Lookup"),
   LOCAL("Static Store");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{LOOKUP, LOCAL};
   }
}
