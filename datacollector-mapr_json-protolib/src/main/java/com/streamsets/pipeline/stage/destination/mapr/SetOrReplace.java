package com.streamsets.pipeline.stage.destination.mapr;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SetOrReplace implements Label {
   SET("Use MapR Set API"),
   REPLACE("Use MapR SetOrReplace API");

   private final String label;

   private SetOrReplace(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SetOrReplace[] $values() {
      return new SetOrReplace[]{SET, REPLACE};
   }
}
