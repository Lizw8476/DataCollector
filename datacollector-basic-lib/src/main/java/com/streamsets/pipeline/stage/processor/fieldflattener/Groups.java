package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FLATTEN("Flatten");

   private String label;

   private Groups(String name) {
      this.label = name;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FLATTEN};
   }
}
