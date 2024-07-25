package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MismatchedTypesOption implements Label {
   PRESERVE_DATA("Preserve the data as returned by Salesforce"),
   TRUNCATE_DATA("Truncate numeric values to match the Salesforce schema"),
   ROUND_DATA("Round numeric values to match the Salesforce schema");

   private final String label;

   private MismatchedTypesOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MismatchedTypesOption[] $values() {
      return new MismatchedTypesOption[]{PRESERVE_DATA, TRUNCATE_DATA, ROUND_DATA};
   }
}
