package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.Label;

public enum AuthenticationMechanism implements Label {
   DEFAULT("Server default"),
   PLAIN("Plain");

   private final String label;

   private AuthenticationMechanism(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationMechanism[] $values() {
      return new AuthenticationMechanism[]{DEFAULT, PLAIN};
   }
}
