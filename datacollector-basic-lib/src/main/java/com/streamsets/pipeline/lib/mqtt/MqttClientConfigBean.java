package com.streamsets.pipeline.lib.mqtt;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.mqtt.connection.MqttConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MqttClientConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(MqttClientConfigBean.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_MQTT",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MqttConnection connection;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Quality of Service",
      defaultValue = "AT_MOST_ONCE",
      description = "Specify the quality of service to publish the message.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "MQTT"
   )
   @ValueChooserModel(QualityOfServiceChooserValues.class)
   public QualityOfService qos;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Client Persistence Mechanism",
      defaultValue = "MEMORY",
      description = "Specify the persistence mechanism used to enable reliable messaging. For messages sent at least once (1) or exactly once (2) to be reliably delivered, messages must be stored on both the client and server until the delivery of the message is complete.",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "MQTT"
   )
   @ValueChooserModel(MqttPersistenceMechanismChooserValues.class)
   public MqttPersistenceMechanism persistenceMechanism;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Client Persistence Data Directory",
      defaultValue = "/tmp",
      description = "Specify the directory for file-based Persistence Mechanism",
      displayPosition = 51,
      displayMode = DisplayMode.ADVANCED,
      group = "MQTT",
      dependsOn = "persistenceMechanism",
      triggeredByValue = {"FILE"}
   )
   public String dataDir;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "60",
      label = "Keep Alive Interval (secs)",
      description = "This value defines the maximum time interval between messages sent or received. ",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "MQTT"
   )
   public int keepAlive;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Clean Session",
      description = "Controls the 'clean session' flag on the MQTT client; refer to MQTT documentation for specifics",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "MQTT"
   )
   public boolean cleanSession;

   public MqttClientConfigBean() {
      this.qos = QualityOfService.AT_MOST_ONCE;
      this.persistenceMechanism = MqttPersistenceMechanism.MEMORY;
      this.dataDir = "";
      this.keepAlive = 60;
   }
}
