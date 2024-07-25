package com.streamsets.pipeline.stage.processor.fieldmerger;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   MERGE;

   public String getLabel() {
      return "Merge";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{MERGE};
   }
}
