package com.streamsets.pipeline.stage.lib.aws;

import com.streamsets.pipeline.api.Label;

public enum AWSCredentialMode implements Label {
   WITH_CREDENTIALS("AWS Keys"),
   WITH_IAM_ROLES("Instance Profile"),
   WITH_ANONYMOUS_CREDENTIALS("None");

   private final String label;

   private AWSCredentialMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AWSCredentialMode[] $values() {
      return new AWSCredentialMode[]{WITH_CREDENTIALS, WITH_IAM_ROLES, WITH_ANONYMOUS_CREDENTIALS};
   }
}
