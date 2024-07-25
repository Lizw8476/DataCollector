package com.streamsets.pipeline.stage.origin.sqs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SqsAttributesOption implements Label {
   NONE("No Attributes"),
   BASIC("Basic Attributes"),
   ALL("All Attributes");

   private final String label;

   private SqsAttributesOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SqsAttributesOption[] $values() {
      return new SqsAttributesOption[]{NONE, BASIC, ALL};
   }
}
