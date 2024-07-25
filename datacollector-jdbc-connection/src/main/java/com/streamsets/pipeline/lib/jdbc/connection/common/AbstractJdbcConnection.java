package com.streamsets.pipeline.lib.jdbc.connection.common;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class AbstractJdbcConnection {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "JDBC Connection String",
      displayPosition = 10,
      group = "#0"
   )
   public String connectionString = "";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Credentials",
      displayPosition = 15,
      group = "#0"
   )
   public boolean useCredentials = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Username",
      displayPosition = 20,
      group = "#1"
   )
   public CredentialValue username;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Password",
      displayPosition = 25,
      group = "#1"
   )
   public CredentialValue password;
}
