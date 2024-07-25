package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationType implements Label {
   NONE("None"),
   USER_PASS("Username/Password"),
   LDAP("LDAP");

   private final String label;

   private AuthenticationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationType[] $values() {
      return new AuthenticationType[]{NONE, USER_PASS, LDAP};
   }
}
