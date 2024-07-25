package com.streamsets.pipeline.stage.destination.bulkapiv2;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Bulk2TargetGroups implements Label {
   FORCE("Salesforce"),
   ADVANCED("Advanced");

   private final String label;

   private Bulk2TargetGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Bulk2TargetGroups[] $values() {
      return new Bulk2TargetGroups[]{FORCE, ADVANCED};
   }
}
