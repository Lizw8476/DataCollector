package com.streamsets.pipeline.stage.processor.fieldmask;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   MASKING;

   public String getLabel() {
      return "Mask";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{MASKING};
   }
}
