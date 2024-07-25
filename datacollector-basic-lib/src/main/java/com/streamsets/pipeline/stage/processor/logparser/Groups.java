package com.streamsets.pipeline.stage.processor.logparser;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   LOG;

   public String getLabel() {
      return "Parse";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{LOG};
   }
}
