package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationMethod implements Label {
   NONE("None"),
   USERNAME_PASSWORD("Username / Password"),
   LDAP("LDAP");

   private final String label;

   private AuthenticationMethod(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationMethod[] $values() {
      return new AuthenticationMethod[]{NONE, USERNAME_PASSWORD, LDAP};
   }
}
