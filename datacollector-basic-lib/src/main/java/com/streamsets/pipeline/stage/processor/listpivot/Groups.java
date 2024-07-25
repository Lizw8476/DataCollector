package com.streamsets.pipeline.stage.processor.listpivot;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   PIVOT;

   public String getLabel() {
      return "Field Pivot";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{PIVOT};
   }
}
