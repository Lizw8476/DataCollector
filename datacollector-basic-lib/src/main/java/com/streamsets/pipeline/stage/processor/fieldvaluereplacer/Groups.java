package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   REPLACE;

   public String getLabel() {
      return "Replace";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{REPLACE};
   }
}
