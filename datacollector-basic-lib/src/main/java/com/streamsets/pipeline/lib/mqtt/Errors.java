package com.streamsets.pipeline.lib.mqtt;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   MQTT_00("MQTT Connection Lost: {}"),
   MQTT_01("Error sending resource. Status: {} Reason: {}"),
   MQTT_02("Error sending resource. Reason: {}"),
   MQTT_03("Error when disconnecting MQTT Client. Reason: {}"),
   MQTT_04("Failed to connect : {}"),
   MQTT_05("Topic cannot be empty"),
   MQTT_06("Invalid topic expression '{}': {}"),
   MQTT_07("Topic White List cannot be empty if topic is resolved at runtime"),
   MQTT_08("Topic expression '{}' generated a null or empty topic for record '{}'"),
   MQTT_09("Topic '{}' resolved from record '{}' is not among the allowed topics"),
   MQTT_10("Error evaluating topic expression '{}' for record '{}': {}");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{MQTT_00, MQTT_01, MQTT_02, MQTT_03, MQTT_04, MQTT_05, MQTT_06, MQTT_07, MQTT_08, MQTT_09, MQTT_10};
   }
}
