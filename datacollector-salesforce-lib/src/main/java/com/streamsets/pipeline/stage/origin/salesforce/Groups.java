package com.streamsets.pipeline.stage.origin.salesforce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FORCE("Salesforce"),
   QUERY("Query"),
   SUBSCRIBE("Subscribe"),
   ADVANCED("Advanced");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FORCE, QUERY, SUBSCRIBE, ADVANCED};
   }
}
