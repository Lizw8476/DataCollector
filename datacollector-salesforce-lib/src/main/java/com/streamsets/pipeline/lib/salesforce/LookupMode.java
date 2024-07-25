package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Label;

public enum LookupMode implements Label {
   QUERY("SOQL Query"),
   RETRIEVE("Retrieve");

   private final String label;

   private LookupMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LookupMode[] $values() {
      return new LookupMode[]{QUERY, RETRIEVE};
   }
}
