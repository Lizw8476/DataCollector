package com.streamsets.pipeline.lib.mqtt;

import com.streamsets.pipeline.api.Label;

public enum MqttPersistenceMechanism implements Label {
   MEMORY("Memory"),
   FILE("File");

   private final String label;

   private MqttPersistenceMechanism(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MqttPersistenceMechanism[] $values() {
      return new MqttPersistenceMechanism[]{MEMORY, FILE};
   }
}
