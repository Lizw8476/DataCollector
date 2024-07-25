package com.streamsets.pipeline.lib.connection.influxdb;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "InfluxDB",
   type = "STREAMSETS_INFLUX",
   description = "Connects to InfluxDB",
   version = 1,
   upgraderDef = "upgrader/InfluxConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(InfluxConnectionGroups.class)
public class InfluxConnection {
   public static final String TYPE = "STREAMSETS_INFLUX";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "URL",
      description = "InfluxDB URL",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String url = "";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue password = () -> {
      return "";
   };
}
