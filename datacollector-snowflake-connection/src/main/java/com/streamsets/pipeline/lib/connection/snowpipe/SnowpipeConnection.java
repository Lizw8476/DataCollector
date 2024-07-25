package com.streamsets.pipeline.lib.connection.snowpipe;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

@ConnectionDef(
   label = "Snowpipe",
   type = "STREAMSETS_SNOWPIPE",
   description = "Defines a Snowpipe Connection",
   version = 2,
   upgraderDef = "upgrader/SnowpipeConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(SnowpipeConnectionGroups.class)
public class SnowpipeConnection {
   public static final String TYPE = "STREAMSETS_SNOWPIPE";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.CREDENTIAL,
      label = "Private Key",
      description = "Private key file content or path to the private key file",
      displayPosition = 20,
      group = "SNOWPIPE"
   )
   public CredentialValue privateKeyPem;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.CREDENTIAL,
      label = "Private Key Password",
      description = "Required only if using Snowpipe to ingest data",
      displayPosition = 30,
      group = "SNOWPIPE"
   )
   public CredentialValue privateKeyPassword;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Use Custom Snowpipe Endpoint",
      displayPosition = 50,
      group = "SNOWPIPE"
   )
   public boolean useCustomSnowflakeEndpoint;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Use TLS",
      displayPosition = 60,
      group = "SNOWPIPE",
      dependencies = {@Dependency(
   configName = "useCustomSnowflakeEndpoint",
   triggeredByValues = {"true"}
)}
   )
   public boolean useTls;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "[SNOWFLAKE ACCOUNT].snowflakecomputing.com",
      type = Type.STRING,
      label = "Custom Snowpipe Host",
      displayPosition = 70,
      group = "SNOWPIPE",
      dependencies = {@Dependency(
   configName = "useCustomSnowflakeEndpoint",
   triggeredByValues = {"true"}
)}
   )
   public String customSnowflakeHost;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "443",
      type = Type.NUMBER,
      label = "Custom Snowpipe Port",
      displayPosition = 80,
      group = "SNOWPIPE",
      dependencies = {@Dependency(
   configName = "useCustomSnowflakeEndpoint",
   triggeredByValues = {"true"}
)}
   )
   public int customSnowflakePort;
}
