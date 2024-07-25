package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationMechanism implements Label {
   DEFAULT("Default"),
   SCRAMSHA1("SCRAM-SHA-1"),
   SCRAMSHA256("SCRAM-SHA-256");

   private final String label;

   private AuthenticationMechanism(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationMechanism[] $values() {
      return new AuthenticationMechanism[]{DEFAULT, SCRAMSHA1, SCRAMSHA256};
   }
}
