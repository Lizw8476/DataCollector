package com.streamsets.pipeline.lib.connection.influxdb2;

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
   label = "InfluxDB 2.x",
   type = "STREAMSETS_INFLUX2",
   description = "Connects to InfluxDB 2.x",
   version = 1,
   upgraderDef = "upgrader/Influx2ConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(Influx2ConnectionGroups.class)
public class Influx2Connection {
   public static final String TYPE = "STREAMSETS_INFLUX2";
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
      label = "Token",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue token = () -> {
      return "";
   };
}
