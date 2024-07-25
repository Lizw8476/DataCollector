package com.streamsets.pipeline.stage.processor.kv;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum LookupMode implements Label {
   RECORD("Per Key in Each Record"),
   BATCH("Per Batch");

   private final String label;

   private LookupMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LookupMode[] $values() {
      return new LookupMode[]{RECORD, BATCH};
   }
}
