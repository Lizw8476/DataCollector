package com.streamsets.pipeline.stage.origin.kinesis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   KINESIS("Kinesis"),
   LEASE_TABLE("Lease Table"),
   ADVANCED("Advanced"),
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
      return new Groups[]{KINESIS, LEASE_TABLE, ADVANCED, DATA_FORMAT};
   }
}
