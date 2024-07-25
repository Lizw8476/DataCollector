package com.streamsets.pipeline.stage.origin.bulkapiv2;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Bulk2SourceGroups implements Label {
   FORCE("Salesforce"),
   QUERY("Query"),
   SUBSCRIBE("Subscribe"),
   ADVANCED("Advanced");

   private final String label;

   private Bulk2SourceGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Bulk2SourceGroups[] $values() {
      return new Bulk2SourceGroups[]{FORCE, QUERY, SUBSCRIBE, ADVANCED};
   }
}
