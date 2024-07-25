package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FirehoseDestinationType implements Label {
   EXISTING("Existing Stream");

   private final String label;

   private FirehoseDestinationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FirehoseDestinationType[] $values() {
      return new FirehoseDestinationType[]{EXISTING};
   }
}
