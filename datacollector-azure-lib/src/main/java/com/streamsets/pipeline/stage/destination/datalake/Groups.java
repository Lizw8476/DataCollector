package com.streamsets.pipeline.stage.destination.datalake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   DATALAKE("Data Lake"),
   OUTPUT("Output Files"),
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
      return new Groups[]{DATALAKE, OUTPUT, DATA_FORMAT};
   }
}
