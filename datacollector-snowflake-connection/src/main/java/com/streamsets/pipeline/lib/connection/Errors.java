package com.streamsets.pipeline.lib.connection;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SNOWFLAKE_CONNECTION_00("An error occurred while trying to obtain OAuth Access Token", "An error occurred while trying to obtain OAuth Access Token: '{}' with response : {}", "Please check the [Snowflake OAuth guide](https://docs.snowflake.com/en/user-guide/oauth-intro) and make sure OAuth is configured properly."),
   SNOWFLAKE_CONNECTION_01("An error occurred while trying to obtain OAuth Access Token.", "An error occurred while trying to obtain OAuth Access Token : {}", "Please check the [Snowflake OAuth guide](https://docs.snowflake.com/en/user-guide/oauth-intro) and make sure OAuth is configured properly."),
   SNOWFLAKE_CONNECTION_02("Failed to obtain Access Token. The Refresh Token or Code Grant specified in the configuration is invalid.", "Failed to obtain Access Token. The Refresh Token or Code Grant specified in the configuration is invalid.", "Please check and update the Refresh Token or Code Grant in the configuration"),
   SNOWFLAKE_CONNECTION_03("OAuth Client ID and OAuth Client Secret are required to make Access Token requests", "OAuth Client ID and OAuth Client Secret are required to make Access Token requests", "To request an Access Token, ensure that both OAuth Client ID and OAuth Client Secret are provided."),
   SNOWFLAKE_CONNECTION_04("OAuth Redirect URI is required to make Access Token requests", "OAuth Redirect URI is required to make Access Token requests", "To generate an Access Token using the Authorization Code, please include the required OAuth Redirect URI in the configuration.");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String humanReadableMessage) {
      this(humanReadableMessage, humanReadableMessage, "");
   }

   private Errors(String humanReadableMessage, String technicalMessage) {
      this(humanReadableMessage, technicalMessage, "");
   }

   private Errors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SNOWFLAKE_CONNECTION_00, SNOWFLAKE_CONNECTION_01, SNOWFLAKE_CONNECTION_02, SNOWFLAKE_CONNECTION_03, SNOWFLAKE_CONNECTION_04};
   }
}
