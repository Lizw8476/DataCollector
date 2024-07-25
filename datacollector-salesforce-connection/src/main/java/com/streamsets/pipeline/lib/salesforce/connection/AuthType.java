package com.streamsets.pipeline.lib.salesforce.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthType implements Label {
   BASIC("Basic Authentication"),
   OAUTH("Connected App with OAuth (JWT Bearer Flow)");

   private String label;

   private AuthType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthType[] $values() {
      return new AuthType[]{BASIC, OAUTH};
   }
}
