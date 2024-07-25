package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Kafka",
   type = "STREAMSETS_KAFKA",
   description = "Connects to Kafka",
   version = 3,
   upgraderDef = "upgrader/KafkaConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(KafkaConnectionGroups.class)
public class KafkaConnection {
   public static final String TYPE = "STREAMSETS_KAFKA";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "localhost:9092",
      label = "Broker URI",
      description = "Comma-separated list of Kafka brokers. Use format <HOST>:<PORT>",
      displayPosition = 10,
      group = "KAFKA"
   )
   public String metadataBrokerList = "localhost:9092";
   @ConfigDefBean(
      groups = {"SECURITY"}
   )
   public KafkaSecurityConfig securityConfig = new KafkaSecurityConfig();
}
