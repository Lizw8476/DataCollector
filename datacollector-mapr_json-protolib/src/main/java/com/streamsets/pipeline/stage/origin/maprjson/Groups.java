package com.streamsets.pipeline.stage.origin.maprjson;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   MAPR_JSON_ORIGIN("MapR DB JSON");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{MAPR_JSON_ORIGIN};
   }
}
