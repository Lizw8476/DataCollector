package com.streamsets.pipeline.lib.mqtt.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "MQTT",
   type = "STREAMSETS_MQTT",
   description = "Connects to MQTT",
   version = 1,
   upgraderDef = "upgrader/MqttConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(MqttConnectionGroups.class)
public class MqttConnection {
   public static final String TYPE = "STREAMSETS_MQTT";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Broker URL",
      defaultValue = "tcp://localhost:1883",
      description = "Specify the MQTT Broker URL",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "MQTT"
   )
   public String brokerUrl = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Client ID",
      defaultValue = "${pipeline:id()}",
      description = "Specify the MQTT Client ID. It must be unique across all clients connecting to the same server.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "MQTT"
   )
   public String clientId = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Credentials",
      description = "Use Username and Password Authentication",
      defaultValue = "false",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "MQTT"
   )
   public boolean useAuth;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 71,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS",
      dependsOn = "useAuth",
      triggeredByValue = {"true"}
   )
   public CredentialValue username;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 72,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS",
      dependsOn = "useAuth",
      triggeredByValue = {"true"}
   )
   public CredentialValue password;
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig = new TlsConfigBean();
}
