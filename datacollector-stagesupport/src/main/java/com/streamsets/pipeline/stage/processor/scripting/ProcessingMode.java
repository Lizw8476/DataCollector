package com.streamsets.pipeline.stage.processor.scripting;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ProcessingMode implements Label {
   RECORD("Record by Record"),
   BATCH("Batch by Batch");

   private String label;

   private ProcessingMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ProcessingMode[] $values() {
      return new ProcessingMode[]{RECORD, BATCH};
   }
}
