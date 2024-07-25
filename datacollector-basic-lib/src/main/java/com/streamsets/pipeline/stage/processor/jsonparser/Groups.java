package com.streamsets.pipeline.stage.processor.jsonparser;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   JSON;

   public String getLabel() {
      return "Parse";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{JSON};
   }
}
