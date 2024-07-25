package com.streamsets.pipeline.stage.processor.dedup;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   DE_DUP;

   public String getLabel() {
      return "Deduplication";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{DE_DUP};
   }
}
