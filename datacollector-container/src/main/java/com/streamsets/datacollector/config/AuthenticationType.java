package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationType implements Label {
   NONE("None"),
   BASIC("Basic"),
   DIGEST("Digest"),
   UNIVERSAL("Universal");

   private final String label;

   private AuthenticationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationType[] $values() {
      return new AuthenticationType[]{NONE, BASIC, DIGEST, UNIVERSAL};
   }
}
