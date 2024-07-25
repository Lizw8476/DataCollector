package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetResetValues;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.KafkaSecurityUtil;
import com.streamsets.pipeline.lib.kafka.TopicSubscriptionType;
import com.streamsets.pipeline.lib.kafka.TopicSubscriptionTypeValues;
import com.streamsets.pipeline.lib.kafka.connection.KafkaConnectionConfigBean;
import com.streamsets.pipeline.lib.kafka.connection.KafkaSecurityOptions;
import com.streamsets.pipeline.stage.origin.kafka.KeyCaptureMode;
import com.streamsets.pipeline.stage.origin.kafka.KeyCaptureModeChooserValues;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MultiKafkaBeanConfig {
   private static final String KAFKA_CONFIGS = "kafkaOptions";
   private static final String KAFKA_CONFIG_BEAN_PREFIX = "conf.";
   private static final String MAX_POLL_RECORDS = "max.poll.records";
   private static final String KAFKA_CONFIG_BEAN_SECURITY_PREFIX = "connectionConfig.connection.securityConfig.";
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
      defaultValue = "streamsetsDataCollector",
      label = "Consumer Group",
      description = "Consumer Group",
      displayPosition = 20,
      group = "KAFKA"
   )
   public String consumerGroup;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Topic Subscription Type",
      defaultValue = "TOPIC_LIST",
      displayPosition = 29,
      group = "KAFKA"
   )
   @ValueChooserModel(TopicSubscriptionTypeValues.class)
   public TopicSubscriptionType topicSubscriptionType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Topic Pattern",
      description = "Regular expression that evaluates to the topic or topics to subscribe to",
      displayPosition = 30,
      dependsOn = "topicSubscriptionType",
      triggeredByValue = {"PATTERN"},
      group = "KAFKA"
   )
   public String topicPattern;
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      type = Type.NUMBER,
      defaultValue = "180000",
      label = "Metadata Refresh Time (ms)",
      description = "Milliseconds to wait before refreshing metadata to discover new topics and partitions. Overrides the Kafka metadata.max.age.ms property.",
      displayPosition = 31,
      min = 1L,
      max = 240000L,
      dependsOn = "topicSubscriptionType",
      triggeredByValue = {"PATTERN"},
      group = "KAFKA"
   )
   public int metadataMaxAgeMS;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "[\"myTopic\"]",
      label = "Topic List",
      description = "List of topics to consume",
      displayPosition = 30,
      dependsOn = "topicSubscriptionType",
      triggeredByValue = {"TOPIC_LIST"},
      group = "KAFKA"
   )
   public List topicList;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Produce Single Record",
      description = "Generates a single record for multiple objects within a message",
      displayPosition = 40,
      group = "KAFKA"
   )
   public boolean produceSingleRecordPerMessage;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of threads to allocate for consuming all topics",
      displayPosition = 50,
      group = "KAFKA"
   )
   public int numberOfThreads;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (records)",
      description = "Maximum number of records per batch",
      displayPosition = 60,
      group = "KAFKA"
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "2000",
      label = "Batch Wait Time (ms)",
      description = "Max time to wait for data before sending a partial or empty batch",
      displayPosition = 70,
      group = "KAFKA"
   )
   public int batchWaitTime;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Auto Offset Reset",
      description = "Strategy to select the position to start consuming messages from the Kafka partition when no offset is currently saved",
      defaultValue = "EARLIEST",
      displayPosition = 80,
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
      displayPosition = 90,
      group = "KAFKA",
      min = 0L
   )
   public long timestampToSearchOffsets;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Configuration properties",
      description = "Additional Kafka properties to pass to the underlying Kafka consumer",
      displayPosition = 100,
      group = "KAFKA"
   )
   public Map<String, String> kafkaOptions;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Override Stage Configurations",
      description = "Enables overriding stage properties with Kafka Configuration properties",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean overrideConfigurations;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Key Deserializer",
      description = "Method used to deserialize the Kafka message key. Set to Confluent when the Avro schema ID is embedded in each message.",
      defaultValue = "STRING",
      dependsOn = "dataFormat",
      triggeredByValue = {"AVRO"},
      displayPosition = 130,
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
      displayPosition = 135,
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
      displayPosition = 136,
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
      displayPosition = 137,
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
      displayPosition = 140,
      group = "KAFKA"
   )
   @ValueChooserModel(ValueDeserializerChooserValues.class)
   public Deserializer valueDeserializer;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include Timestamps",
      description = "Includes the timestamps inherited from Kafka in the record header",
      displayPosition = 130,
      group = "KAFKA"
   )
   public boolean timestampsEnabled;

   public MultiKafkaBeanConfig() {
      this.topicSubscriptionType = TopicSubscriptionType.TOPIC_LIST;
      this.topicList = new ArrayList();
      this.overrideConfigurations = false;
      this.keyDeserializer = Deserializer.STRING;
      this.keyCaptureMode = KeyCaptureMode.NONE;
      this.valueDeserializer = Deserializer.DEFAULT;
   }

   public void init(Stage.Context context, List issues) {
      if (this.connectionConfig.connection.securityConfig.securityOption != null && this.connectionConfig.connection.securityConfig.securityOption.equals(KafkaSecurityOptions.CUSTOM)) {
         KafkaSecurityUtil.validateCustomProperties(this.connectionConfig.connection.securityConfig, KafkaDestinationGroups.SECURITY.name(), "connectionConfig.connection.securityConfig.customSecurityProperties", issues, context);
      }

      KafkaSecurityUtil.validateAdditionalProperties(this.connectionConfig.connection.securityConfig, this.kafkaOptions, this.overrideConfigurations, KafkaOriginGroups.KAFKA.name(), "conf.kafkaOptions", issues, context);
      if (!this.overrideConfigurations) {
         this.validateAdditionalProperties(context, issues);
      }

   }

   private void validateAdditionalProperties(Stage.Context context, List issues) {
      Set forbiddenProperties = new HashSet(Arrays.asList("bootstrap.servers", "group.id", "max.poll.records", "key.deserializer", "value.deserializer", "schema.registry.url"));
      if (!this.dataFormatConfig.basicAuth.get().isEmpty()) {
         forbiddenProperties.addAll(Arrays.asList("basic.auth.credentials.source", "basic.auth.user.info"));
      }

      forbiddenProperties.retainAll(this.kafkaOptions.keySet());
      if (!forbiddenProperties.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.KAFKA.name(), "conf.kafkaOptions", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
