package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FirehoseGroups implements Label {
   KINESIS("Kinesis"),
   DATA_FORMAT("Data Format");

   private final String label;

   private FirehoseGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FirehoseGroups[] $values() {
      return new FirehoseGroups[]{KINESIS, DATA_FORMAT};
   }
}
