package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ForceRepeatQuery implements Label {
   NO_REPEAT("No repeat"),
   FULL("Repeat full query"),
   INCREMENTAL("Repeat incremental query");

   private final String label;

   private ForceRepeatQuery(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ForceRepeatQuery[] $values() {
      return new ForceRepeatQuery[]{NO_REPEAT, FULL, INCREMENTAL};
   }
}
