package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetResetValues;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.connection.KafkaConnectionConfigBean;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KafkaConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDefBean
   public KafkaConnectionConfigBean connectionConfig = new KafkaConnectionConfigBean();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Format of data in the topic",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "localhost:2181",
      label = "ZooKeeper URI",
      description = "Comma-separated list of ZooKeepers followed by optional chroot path. Use format: <HOST1>:<PORT1>,<HOST2>:<PORT2>,<HOST3>:<PORT3>/<ital><CHROOT_PATH></ital>",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   public String zookeeperConnect;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "streamsetsDataCollector",
      label = "Consumer Group",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "KAFKA"
   )
   public String consumerGroup;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "topicName",
      label = "Topic",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "KAFKA"
   )
   public String topic;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Produce Single Record",
      description = "Generates a single record for multiple objects within a message",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   public boolean produceSingleRecordPerMessage;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (records)",
      description = "Max number of records per batch (Standalone only)",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "2000",
      label = "Batch Wait Time (ms)",
      description = "Max time to wait for data before sending a partial or empty batch",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA",
      min = 1L,
      max = 2147483647L
   )
   public int maxWaitTime;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Rate Limit Per Partition (Kafka messages)",
      description = "Max number of messages to read per batch per partition(Cluster Mode only)",
      displayPosition = 85,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA",
      min = 1L,
      max = 2147483647L
   )
   public int maxRatePerPartition;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Key Deserializer",
      description = "Method used to deserialize the Kafka message key. Set to Confluent when the Avro schema ID is embedded in each message.",
      defaultValue = "STRING",
      dependsOn = "dataFormat",
      triggeredByValue = {"AVRO"},
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   @ValueChooserModel(KeyDeserializerChooserValues.class)
   public Deserializer keyDeserializer;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Key Capture Mode",
      description = "Controls how the Kafka message key is stored in the record.",
      defaultValue = "NONE",
      displayPosition = 95,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   @ValueChooserModel(KeyCaptureModeChooserValues.class)
   public KeyCaptureMode keyCaptureMode;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Key Capture Header Attribute",
      description = "Sets the record header attribute name where the message key will be stored.",
      defaultValue = "kafkaMessageKey",
      displayPosition = 98,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA",
      dependsOn = "keyCaptureMode",
      triggeredByValue = {"RECORD_HEADER", "RECORD_HEADER_AND_FIELD"}
   )
   public String keyCaptureAttribute;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Key Capture Field",
      description = "Sets the record field where the message key will be stored.",
      defaultValue = "/kafkaMessageKey",
      displayPosition = 99,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA",
      dependsOn = "keyCaptureMode",
      triggeredByValue = {"RECORD_FIELD", "RECORD_HEADER_AND_FIELD"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String keyCaptureField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Value Deserializer",
      description = "Method used to deserialize the Kafka message value. Set to Confluent when the Avro schema ID is embedded in each message.",
      defaultValue = "DEFAULT",
      dependsOn = "dataFormat",
      triggeredByValue = {"AVRO"},
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   @ValueChooserModel(ValueDeserializerChooserValues.class)
   public Deserializer valueDeserializer;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Auto Offset Reset",
      description = "Strategy to select the position to start consuming messages from the Kafka partition when no offset is currently saved",
      defaultValue = "EARLIEST",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "KAFKA"
   )
   @ValueChooserModel(KafkaAutoOffsetResetValues.class)
   public KafkaAutoOffsetReset kafkaAutoOffsetReset;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Auto Offset Reset Timestamp (ms)",
      description = "Date in milliseconds from which to start consuming messages. Default is January 1st, 1970",
      defaultValue = "0",
      dependsOn = "kafkaAutoOffsetReset",
      triggeredByValue = {"TIMESTAMP"},
      displayPosition = 115,
      displayMode = DisplayMode.BASIC,
      group = "KAFKA",
      min = 0L
   )
   public long timestampToSearchOffsets;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Kafka Configuration",
      description = "Additional Kafka properties to pass to the underlying Kafka consumer",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      group = "KAFKA"
   )
   public Map<String, String> kafkaConsumerConfigs;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Override Stage Configurations",
      description = "Enables overriding stage properties with Kafka Configuration properties",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   public boolean overrideConfigurations;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include Timestamps",
      description = "Includes the timestamps inherited from Kafka in the record header",
      displayPosition = 150,
      displayMode = DisplayMode.ADVANCED,
      group = "KAFKA"
   )
   public boolean timestampsEnabled;

   public KafkaConfigBean() {
      this.keyDeserializer = Deserializer.STRING;
      this.keyCaptureMode = KeyCaptureMode.NONE;
      this.valueDeserializer = Deserializer.DEFAULT;
      this.kafkaConsumerConfigs = new HashMap();
      this.overrideConfigurations = false;
   }

   public void init(Stage.Context context, List issues) {
      if (this.keyDeserializer == Deserializer.CONFLUENT || this.valueDeserializer == Deserializer.CONFLUENT) {
         try {
            this.getClass().getClassLoader().loadClass(Deserializer.CONFLUENT.getKeyClass());
         } catch (ClassNotFoundException var4) {
            issues.add(context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.keyDeserializer", KafkaErrors.KAFKA_44, new Object[0]));
         }

         if (this.dataFormatConfig.schemaRegistryUrls == null || this.dataFormatConfig.schemaRegistryUrls.isEmpty()) {
            issues.add(context.createConfigIssue(KafkaOriginGroups.DATA_FORMAT.name(), "kafkaConfigBean.dataFormatConfig.schemaRegistryUrls", KafkaErrors.KAFKA_43, new Object[0]));
         }
      }

   }
}
