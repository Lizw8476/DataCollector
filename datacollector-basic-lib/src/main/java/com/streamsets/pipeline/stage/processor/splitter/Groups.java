package com.streamsets.pipeline.stage.processor.splitter;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FIELD_SPLITTER;

   public String getLabel() {
      return "Split";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FIELD_SPLITTER};
   }
}
