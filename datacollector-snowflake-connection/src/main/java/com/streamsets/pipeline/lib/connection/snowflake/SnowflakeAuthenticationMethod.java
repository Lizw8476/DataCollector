package com.streamsets.pipeline.lib.connection.snowflake;

import com.streamsets.pipeline.api.Label;

public enum SnowflakeAuthenticationMethod implements Label {
   CREDENTIALS("User Credentials", "snowflake"),
   KEYPAIR("Key Pair Path", "snowflake_jwt"),
   KEYPAIR_CONTENT("Key Pair Content", "snowflake_jwt"),
   OAUTH("OAuth", "oauth"),
   NONE("None", "");

   private final String label;
   private final String authenticator;

   private SnowflakeAuthenticationMethod(String label, String authenticator) {
      this.label = label;
      this.authenticator = authenticator;
   }

   public String getLabel() {
      return this.label;
   }

   public String getAuthenticator() {
      return this.authenticator;
   }

   // $FF: synthetic method
   private static SnowflakeAuthenticationMethod[] $values() {
      return new SnowflakeAuthenticationMethod[]{CREDENTIALS, KEYPAIR, KEYPAIR_CONTENT, OAUTH, NONE};
   }
}
