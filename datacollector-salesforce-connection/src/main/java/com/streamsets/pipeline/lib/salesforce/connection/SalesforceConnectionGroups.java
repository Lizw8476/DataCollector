package com.streamsets.pipeline.lib.salesforce.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SalesforceConnectionGroups implements Label {
   FORCE("Salesforce"),
   ADVANCED("Advanced");

   private final String label;

   private SalesforceConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SalesforceConnectionGroups[] $values() {
      return new SalesforceConnectionGroups[]{FORCE, ADVANCED};
   }
}
