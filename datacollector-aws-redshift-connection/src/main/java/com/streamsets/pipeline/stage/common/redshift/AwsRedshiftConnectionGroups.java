package com.streamsets.pipeline.stage.common.redshift;

import com.streamsets.pipeline.api.Label;

public enum AwsRedshiftConnectionGroups implements Label {
   REDSHIFT("Redshift"),
   CREDENTIALS("Credentials");

   private final String label;

   private AwsRedshiftConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AwsRedshiftConnectionGroups[] $values() {
      return new AwsRedshiftConnectionGroups[]{REDSHIFT, CREDENTIALS};
   }
}
