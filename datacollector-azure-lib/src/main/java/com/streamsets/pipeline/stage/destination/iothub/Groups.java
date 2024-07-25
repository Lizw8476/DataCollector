package com.streamsets.pipeline.stage.destination.iothub;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   IOT_HUB("IoT Hub"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{IOT_HUB, DATA_FORMAT};
   }
}
