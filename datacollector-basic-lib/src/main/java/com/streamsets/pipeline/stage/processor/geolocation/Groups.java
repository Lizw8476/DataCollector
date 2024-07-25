package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   GEOLOCATION;

   public String getLabel() {
      return "Geolocation";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{GEOLOCATION};
   }
}
