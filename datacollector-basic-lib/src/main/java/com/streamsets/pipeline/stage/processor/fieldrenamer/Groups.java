package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   RENAME;

   public String getLabel() {
      return "Rename";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{RENAME};
   }
}
