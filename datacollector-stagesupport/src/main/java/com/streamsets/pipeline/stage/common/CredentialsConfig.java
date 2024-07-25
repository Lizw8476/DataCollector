package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CredentialsConfig {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Credentials",
      displayPosition = 2000,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean useCredentials = true;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Username",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Password",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   public CredentialValue password = () -> {
      return "";
   };
}
