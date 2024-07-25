package com.streamsets.pipeline.lib.mqtt.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MqttConnectionGroups implements Label {
   MQTT("Mqtt"),
   SECURITY("Security"),
   CREDENTIALS("Credentials"),
   TLS("TLS");

   private final String label;

   private MqttConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MqttConnectionGroups[] $values() {
      return new MqttConnectionGroups[]{MQTT, SECURITY, CREDENTIALS, TLS};
   }
}
