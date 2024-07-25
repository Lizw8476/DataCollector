package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.Map;

public class BasicPropertiesConfig {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Set AMQP Message Properties",
      description = "Set AMQP Message Properties",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean setAMQPMessageProperties = false;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Content-Type",
      description = "Content Type",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String contentType;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Content-Encoding",
      description = "Content Encoding",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String contentEncoding;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Headers",
      description = "Headers",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public Map<String, String> headers;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "NON_PERSISTENT",
      label = "Delivery Mode",
      description = "DeliveryMode",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   @ValueChooserModel(DeliveryModeChooserValues.class)
   public DeliveryMode deliveryMode;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "ZERO",
      label = "Priority",
      description = "Priority",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   @ValueChooserModel(PriorityChooserValues.class)
   public Priority priority;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Correlation Id",
      description = "Correlation Id",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String correlationId;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Reply To",
      description = "Reply To",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String replyTo;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Set Expiration",
      description = "Sets the expiration time in message properties",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public boolean setExpiration;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Expiration",
      description = "Expiration Time",
      displayPosition = 135,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setExpiration",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public short expiration;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Message Id",
      description = "Message Id",
      displayPosition = 140,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String messageId;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Set Current Time",
      description = "Set Current Time Stamp",
      displayPosition = 150,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public boolean setCurrentTime;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "",
      label = "Time Stamp",
      description = "Time Stamp",
      displayPosition = 160,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "setCurrentTime",
      triggeredByValue = {"false"}
   )
   public long timestamp;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Message Type",
      description = "Message Type",
      displayPosition = 170,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String type;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "User Id",
      description = "Optional user ID. Verified by RabbitMQ against the actual connection username.",
      displayPosition = 180,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String userId;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "App Id",
      description = "Identifier of the application that produced the message.",
      displayPosition = 190,
      displayMode = DisplayMode.BASIC,
      dependsOn = "setAMQPMessageProperties",
      triggeredByValue = {"true"},
      group = "#0"
   )
   public String appId;

   public BasicPropertiesConfig() {
      this.deliveryMode = DeliveryMode.NON_PERSISTENT;
      this.priority = Priority.ZERO;
      this.setExpiration = false;
      this.expiration = 0;
      this.setCurrentTime = true;
   }
}
