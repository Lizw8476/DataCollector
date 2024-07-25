package com.streamsets.pipeline.lib.connection.cassandra;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthProviderOption implements Label {
   NONE("None"),
   PLAINTEXT("Username/Password"),
   DSE_PLAINTEXT("Username/Password (DSE)"),
   KERBEROS("Kerberos (DSE)");

   private final String label;

   private AuthProviderOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthProviderOption[] $values() {
      return new AuthProviderOption[]{NONE, PLAINTEXT, DSE_PLAINTEXT, KERBEROS};
   }
}
