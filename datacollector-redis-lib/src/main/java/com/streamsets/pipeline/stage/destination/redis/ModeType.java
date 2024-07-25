package com.streamsets.pipeline.stage.destination.redis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ModeType implements Label {
   BATCH("Batch"),
   PUBLISH("Publish");

   private String label;

   private ModeType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ModeType[] $values() {
      return new ModeType[]{BATCH, PUBLISH};
   }
}
