package com.streamsets.pipeline.stage.processor.zip;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   ZIP;

   public String getLabel() {
      return "Zip";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{ZIP};
   }
}
