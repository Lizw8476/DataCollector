package com.streamsets.pipeline.stage.processor.bulk2lookup;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Bulk2LookupProcessorGroups implements Label {
   FORCE("Salesforce"),
   QUERY("Lookup"),
   ADVANCED("Advanced");

   private final String label;

   private Bulk2LookupProcessorGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Bulk2LookupProcessorGroups[] $values() {
      return new Bulk2LookupProcessorGroups[]{FORCE, QUERY, ADVANCED};
   }
}
