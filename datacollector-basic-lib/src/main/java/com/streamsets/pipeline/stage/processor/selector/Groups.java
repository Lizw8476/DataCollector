package com.streamsets.pipeline.stage.processor.selector;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   CONDITIONS;

   public String getLabel() {
      return "Conditions";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{CONDITIONS};
   }
}
