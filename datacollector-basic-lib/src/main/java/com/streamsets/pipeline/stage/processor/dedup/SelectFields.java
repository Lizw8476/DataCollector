package com.streamsets.pipeline.stage.processor.dedup;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SelectFields implements Label {
   ALL_FIELDS("All Fields"),
   SPECIFIED_FIELDS("Specified Fields");

   private final String label;

   private SelectFields(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SelectFields[] $values() {
      return new SelectFields[]{ALL_FIELDS, SPECIFIED_FIELDS};
   }
}
