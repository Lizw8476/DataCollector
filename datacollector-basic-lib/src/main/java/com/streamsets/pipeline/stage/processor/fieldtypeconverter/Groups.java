package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   TYPE_CONVERSION;

   public String getLabel() {
      return "Conversions";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{TYPE_CONVERSION};
   }
}
