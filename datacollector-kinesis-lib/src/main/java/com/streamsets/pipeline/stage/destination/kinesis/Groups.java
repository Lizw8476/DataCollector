package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   KINESIS("Kinesis"),
   DATA_FORMAT("Data Format"),
   RESPONSE("Response");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{KINESIS, DATA_FORMAT, RESPONSE};
   }
}
