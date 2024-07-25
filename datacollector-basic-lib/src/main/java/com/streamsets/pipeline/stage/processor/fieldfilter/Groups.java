package com.streamsets.pipeline.stage.processor.fieldfilter;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FILTER;

   public String getLabel() {
      return "Remove/Keep";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FILTER};
   }
}
