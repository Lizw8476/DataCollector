package com.streamsets.pipeline.stage.destination.kafka;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.security.kafka.KafkaKerberosUtil;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.AvroSchemaLookupMode;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.DestinationAvroSchemaSource;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import com.streamsets.pipeline.kafka.api.ProducerFactorySettings;
import com.streamsets.pipeline.kafka.api.ProducerKeyFormat;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducer;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;
import com.streamsets.pipeline.lib.el.AvroEL;
import com.streamsets.pipeline.lib.el.Base64EL;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.KafkaSecurityUtil;
import com.streamsets.pipeline.lib.kafka.connection.KafkaConnectionConfigBean;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.avro.generic.GenericRecord;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaTargetConfig {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaTargetConfig.class);
   private static final String MESSAGE_SEND_MAX_RETRIES_KEY = "message.send.max.retries";
   private static final int MESSAGE_SEND_MAX_RETRIES_DEFAULT = 10;
   private static final String RETRY_BACKOFF_MS_KEY = "retry.backoff.ms";
   private static final long RETRY_BACKOFF_MS_DEFAULT = 1000L;
   private static final int TOPIC_WARN_SIZE = 500;
   private static final String KAFKA_CONFIG_BEAN_PREFIX = "conf.";
   private static final String KAFKA_CONFIGS = "kafkaProducerConfigs";
   public static final String KAFKA_CONNECTION_CONFIG_BEAN_PREFIX = "conf.connectionConfig.connection.";
   private static final String KAFKA_CONFIG_BEAN_SECURITY_PREFIX = "conf.connectionConfig.connection.securityConfig.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(ProducerDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "STRING",
      label = "Message Key Format",
      displayPosition = 2,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(ProducerKeyFormatChooserValues.class)
   public ProducerKeyFormat messageKeyFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig = new DataGeneratorFormatConfig();
   @ConfigDefBean
   public KafkaConnectionConfigBean connectionConfig = new KafkaConnectionConfigBean();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Runtime Topic Resolution",
      description = "Select topic at runtime based on the field values in the record",
      displayPosition = 15,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean runtimeTopicResolution;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${record:value('/topic')}",
      label = "Topic Expression",
      description = "An expression that resolves to the name of the topic to use",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class},
      group = "#0",
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "runtimeTopicResolution",
      triggeredByValue = {"true"}
   )
   public String topicExpression;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      lines = 5,
      defaultValue = "*",
      label = "Topic White List",
      description = "A comma-separated list of valid topic names. Records with invalid topic names are treated as error records. '*' indicates that all topic names are allowed.",
      displayPosition = 23,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "runtimeTopicResolution",
      triggeredByValue = {"true"}
   )
   public String topicWhiteList;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "topicName",
      label = "Topic",
      description = "",
      displayPosition = 25,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "runtimeTopicResolution",
      triggeredByValue = {"false"}
   )
   public String topic;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ROUND_ROBIN",
      label = "Partition Strategy",
      description = "Strategy to select a partition to write to",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(PartitionStrategyChooserValues.class)
   public PartitionStrategy partitionStrategy;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${0}",
      label = "Partition Expression",
      description = "When using the default partition strategy, enter an expression to evaluate the partition key from record, which will be used with hash function to determine the topic's partition. When using Expression, enter an expression that determines the partition number. ",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "partitionStrategy",
      triggeredByValue = {"EXPRESSION", "DEFAULT"},
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String partition;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "One Message per Batch",
      description = "Generates a single Kafka message with all records in the batch",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean singleMessagePerBatch;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Key Serializer",
      description = "Method used to serialize the Kafka message key. Set to Confluent to embed the Avro schema ID in each message the destination writes.",
      defaultValue = "STRING",
      displayPosition = 440,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "messageKeyFormat",
      triggeredByValue = {"AVRO"},
      group = "KAFKA"
   )
   @ValueChooserModel(KeySerializerChooserValues.class)
   public Serializer keySerializer;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Value Serializer",
      description = "Method used to serialize the Kafka message value. Set to Confluent to embed the Avro schema ID in each message the destination writes.",
      defaultValue = "DEFAULT",
      displayPosition = 450,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "dataFormat",
      triggeredByValue = {"AVRO"},
      group = "KAFKA"
   )
   @ValueChooserModel(ValueSerializerChooserValues.class)
   public Serializer valueSerializer;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Kafka Configuration",
      description = "Additional Kafka properties to pass to the underlying Kafka producer",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map<String, String> kafkaProducerConfigs;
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
      required = false,
      type = Type.STRING,
      defaultValue = "${avro:decode(record:attribute('avroKeySchema'),base64:decodeBytes(record:attribute('kafkaMessageKey')))}",
      label = "Kafka Message Key",
      description = "The Kafka message key",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "messageKeyFormat",
      triggeredByValue = {"AVRO"},
      group = "#0",
      elDefs = {AvroEL.class, RecordEL.class, Base64EL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String avroMessageKey;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${record:attribute('kafkaMessageKey')}",
      label = "Kafka Message Key",
      description = "The Kafka message key",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "messageKeyFormat",
      triggeredByValue = {"STRING"},
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String stringMessageKey;
   private SdcKafkaProducer kafkaProducer;
   private SdcKafkaValidationUtil kafkaValidationUtil;
   private ELEval partitionEval;
   private ELVars partitionVars;
   private ELEval topicEval;
   private ELVars topicVars;
   private ELVars messageKeyVars;
   private ELEval messageKeyEval;
   private Set allowedTopics;
   private boolean allowAllTopics;
   private List kafkaBrokers;
   private Map topicPartitionMap;
   private Map invalidTopicMap;
   private int messageSendMaxRetries;
   private long retryBackoffMs;
   private String keytabFileName;
   private KafkaKerberosUtil kafkaKerberosUtil;

   public KafkaTargetConfig() {
      this.keySerializer = Serializer.STRING;
      this.valueSerializer = Serializer.DEFAULT;
      this.kafkaProducerConfigs = new HashMap();
      this.overrideConfigurations = false;
   }

   public void init(Stage.Context context, List issues) {
      this.init(context, this.dataFormat, false, issues);
   }

   public void init(Stage.Context context, boolean sendResponse, List issues) {
      this.init(context, this.dataFormat, sendResponse, issues);
   }

   public void init(Stage.Context context, DataFormat dataFormat, boolean sendResponse, List issues) {
      this.kafkaKerberosUtil = new KafkaKerberosUtil(context.getConfiguration());
      Utils.checkNotNull(this.kafkaKerberosUtil, "kafkaKerberosUtil");
      this.dataGeneratorFormatConfig.init(context, dataFormat, KafkaDestinationGroups.KAFKA.name(), "conf.dataGeneratorFormatConfig.", issues);
      this.validateMessageKeySerializerConfig(context, issues);
      this.validateMessageKeyExpression(context, issues);
      if (this.valueSerializer == Serializer.CONFLUENT || this.keySerializer == Serializer.CONFLUENT) {
         this.validateConfluentSerializerConfigs(context, issues);
      }

      List schemaRegistryUrls = new ArrayList();
      String userInfo = "";
      if (this.dataGeneratorFormatConfig.avroSchemaSource == DestinationAvroSchemaSource.REGISTRY && !this.dataGeneratorFormatConfig.schemaRegistryUrls.isEmpty()) {
         schemaRegistryUrls = this.dataGeneratorFormatConfig.schemaRegistryUrls;
         userInfo = this.dataGeneratorFormatConfig.basicAuthUserInfo.get();
      } else if (this.dataGeneratorFormatConfig.registerSchema && !this.dataGeneratorFormatConfig.schemaRegistryUrlsForRegistration.isEmpty()) {
         schemaRegistryUrls = this.dataGeneratorFormatConfig.schemaRegistryUrlsForRegistration;
         userInfo = this.dataGeneratorFormatConfig.basicAuthUserInfoForRegistration.get();
      }

      if (!this.overrideConfigurations) {
         this.validateAdditionalProperties(userInfo, issues, context);
      }

      this.putConfig("key.serializer", this.keySerializer.getKeyClass());
      this.putConfig("value.serializer", this.valueSerializer.getValueClass());
      this.putConfig("schema.registry.url", Joiner.on(",").join((Iterable)schemaRegistryUrls));
      if (userInfo != null && !userInfo.isEmpty()) {
         this.putConfig("basic.auth.credentials.source", "USER_INFO");
         this.putConfig("basic.auth.user.info", userInfo);
      }

      this.topicPartitionMap = new HashMap();
      this.allowedTopics = new HashSet();
      this.invalidTopicMap = new HashMap();
      this.allowAllTopics = false;
      this.kafkaValidationUtil = SdcKafkaValidationUtilFactory.getInstance().create(this.overrideConfigurations);
      this.kafkaBrokers = this.kafkaValidationUtil.validateKafkaBrokerConnectionString(issues, this.connectionConfig.connection.metadataBrokerList, KafkaDestinationGroups.KAFKA.name(), "conf.connectionConfig.connection.metadataBrokerList", context);
      KafkaSecurityUtil.validateCustomProperties(this.connectionConfig.connection.securityConfig, KafkaDestinationGroups.SECURITY.name(), "conf.connectionConfig.connection.securityConfig.customSecurityProperties", issues, context);
      KafkaSecurityUtil.validateAdditionalProperties(this.connectionConfig.connection.securityConfig, this.kafkaProducerConfigs, this.overrideConfigurations, KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", issues, context);
      KafkaSecurityUtil.addSecurityConfigs(this.connectionConfig.connection.securityConfig, this.kafkaProducerConfigs, this.overrideConfigurations);
      if (this.connectionConfig.connection.securityConfig.provideKeytab && this.kafkaValidationUtil.isProvideKeytabAllowed(issues, context)) {
         this.keytabFileName = this.kafkaKerberosUtil.saveUserKeytab(this.connectionConfig.connection.securityConfig.userKeytab.get(), this.connectionConfig.connection.securityConfig.userPrincipal, this.kafkaProducerConfigs, issues, context);
      }

      boolean validateTopicExists = !this.runtimeTopicResolution;
      if (this.runtimeTopicResolution) {
         if (this.topicExpression == null || this.topicExpression.trim().isEmpty()) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.topicExpression", KafkaErrors.KAFKA_05, new Object[0]));
         }

         this.validateTopicExpression(context, issues);
         this.validateTopicWhiteList(context, issues, this.kafkaBrokers);
      } else {
         if (this.topic.startsWith("${")) {
            this.topicEval = context.createELEval("topic");
            this.topicVars = context.createELVars();

            try {
               this.topic = (String)this.topicEval.eval(this.topicVars, this.topic, String.class);
            } catch (Exception var11) {
               validateTopicExists = false;
               issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.topic", KafkaErrors.KAFKA_61, new Object[]{this.topic, var11.toString(), var11}));
            }
         }

         if (issues.isEmpty() && validateTopicExists) {
            this.validateTopicExistence(context, issues, this.topic);
         }
      }

      this.validatePartitionExpression(context, issues);
      this.validateKafkaProducerConfigs(context, issues);
      if (issues.isEmpty()) {
         ProducerFactorySettings settings = new ProducerFactorySettings(new HashMap(this.kafkaProducerConfigs), this.partitionStrategy, this.connectionConfig.connection.metadataBrokerList, dataFormat, sendResponse, this.overrideConfigurations);
         this.kafkaProducer = SdcKafkaProducerFactory.create(settings).create();

         try {
            this.kafkaProducer.validate(issues, context);
            this.kafkaProducer.init();
         } catch (StageException var10) {
            issues.add(context.createConfigIssue(null, null, var10.getErrorCode(), var10.getParams()));
         }
      }

   }

   private void validateMessageKeySerializerConfig(Stage.Context context, List issues) {
      if (this.messageKeyFormat == ProducerKeyFormat.AVRO && this.keySerializer != Serializer.CONFLUENT) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.keySerializer", KafkaErrors.KAFKA_77, new Object[]{this.keySerializer}));
      }

   }

   private void validateConfluentSerializerConfigs(Stage.Context context, List issues) {
      try {
         this.getClass().getClassLoader().loadClass(Serializer.CONFLUENT.getKeyClass());
      } catch (ClassNotFoundException var4) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.keyDeserializer", KafkaErrors.KAFKA_73, new Object[0]));
      }

      if (this.dataGeneratorFormatConfig.includeSchema) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.DATA_FORMAT.name(), "conf.dataGeneratorFormatConfig.includeSchema", KafkaErrors.KAFKA_70, new Object[0]));
      }

      if (this.dataGeneratorFormatConfig.schemaRegistryUrls.isEmpty() && this.dataGeneratorFormatConfig.schemaRegistryUrlsForRegistration.isEmpty()) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.DATA_FORMAT.name(), "conf.dataGeneratorFormatConfig.schemaRegistryUrls", KafkaErrors.KAFKA_71, new Object[0]));
      }

      if (this.dataGeneratorFormatConfig.avroSchemaSource == DestinationAvroSchemaSource.REGISTRY) {
         if (this.dataGeneratorFormatConfig.schemaLookupMode == AvroSchemaLookupMode.ID && this.dataGeneratorFormatConfig.schemaId < 1) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.DATA_FORMAT.name(), "conf.dataGeneratorFormatConfig.schemaId", KafkaErrors.KAFKA_72, new Object[0]));
         }

         if (this.dataGeneratorFormatConfig.schemaLookupMode == AvroSchemaLookupMode.SUBJECT && StringUtils.isEmpty(this.dataGeneratorFormatConfig.subject)) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.DATA_FORMAT.name(), "conf.dataGeneratorFormatConfig.subject", KafkaErrors.KAFKA_72, new Object[0]));
         }
      } else if (StringUtils.isEmpty(this.dataGeneratorFormatConfig.subjectToRegister)) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.DATA_FORMAT.name(), "conf.dataGeneratorFormatConfig.subjectToRegister", KafkaErrors.KAFKA_72, new Object[0]));
      }

   }

   public void destroy() {
      if (this.kafkaProducer != null) {
         this.kafkaProducer.destroy();
      }

   }

   public void destroy(Stage.Context context) {
      this.kafkaKerberosUtil.deleteUserKeytabIfExists(this.keytabFileName, context);
      this.destroy();
   }

   private void validatePartitionExpression(Stage.Context context, List issues) {
      if (this.partitionStrategy == PartitionStrategy.EXPRESSION || this.partitionStrategy == PartitionStrategy.DEFAULT) {
         this.partitionEval = context.createELEval("partition");
         this.partitionVars = context.createELVars();
         ELUtils.validateExpression(this.partition, context, KafkaDestinationGroups.KAFKA.name(), "conf.partition", KafkaErrors.KAFKA_57, issues);
      }

   }

   private void validateTopicExpression(Stage.Context context, List issues) {
      this.topicEval = context.createELEval("topicExpression");
      this.topicVars = context.createELVars();
      ELUtils.validateExpression(this.topicExpression, context, KafkaDestinationGroups.KAFKA.name(), "conf.topicExpression", KafkaErrors.KAFKA_61, issues);
   }

   private void validateTopicExistence(Stage.Context context, List issues, String topic) {
      boolean valid = this.kafkaValidationUtil.validateTopicExistence(context, KafkaDestinationGroups.KAFKA.name(), "conf.topic", this.kafkaBrokers, this.connectionConfig.connection.metadataBrokerList, topic, new HashMap(this.kafkaProducerConfigs), issues, true);
      if (valid) {
         try {
            int partitionCount = this.kafkaValidationUtil.getPartitionCount(this.connectionConfig.connection.metadataBrokerList, topic, new HashMap(this.kafkaProducerConfigs), this.messageSendMaxRetries, this.retryBackoffMs);
            if (partitionCount != -1) {
               this.allowedTopics.add(topic);
               this.topicPartitionMap.put(topic, partitionCount);
            }
         } catch (Exception var6) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "topic", KafkaErrors.KAFKA_11, new Object[]{topic, this.connectionConfig.connection.metadataBrokerList, var6.toString(), var6}));
         }
      }

   }

   private void validateTopicWhiteList(Stage.Context context, List issues, List kafkaBrokers) {
      if (StringUtils.isEmpty(this.topicWhiteList)) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.topicWhiteList", KafkaErrors.KAFKA_64, new Object[0]));
      } else if ("*".equals(this.topicWhiteList)) {
         this.allowAllTopics = true;
      } else if (kafkaBrokers != null && !kafkaBrokers.isEmpty()) {
         String[] topics = this.topicWhiteList.split(",");
         String[] var5 = topics;
         int var6 = topics.length;

         for(int var7 = 0; var7 < var6; ++var7) {
            String t = var5[var7];
            t = t.trim();
            this.validateTopicExistence(context, issues, t);
         }
      }

   }

   private void validateKafkaProducerConfigs(Stage.Context context, List issues) {
      if (this.kafkaProducerConfigs.containsKey("message.send.max.retries")) {
         try {
            this.messageSendMaxRetries = Integer.parseInt(((String)this.kafkaProducerConfigs.get("message.send.max.retries")).trim());
         } catch (NumberFormatException | NullPointerException var5) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_66, new Object[]{"message.send.max.retries", "integer", var5.toString(), var5}));
         }

         if (this.messageSendMaxRetries < 0) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_66, new Object[]{"message.send.max.retries", "integer"}));
         }
      } else {
         this.messageSendMaxRetries = 10;
      }

      if (this.kafkaProducerConfigs.containsKey("retry.backoff.ms")) {
         try {
            this.retryBackoffMs = Long.parseLong(((String)this.kafkaProducerConfigs.get("retry.backoff.ms")).trim());
         } catch (NumberFormatException | NullPointerException var4) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_66, new Object[]{"retry.backoff.ms", "long", var4.toString(), var4}));
         }

         if (this.retryBackoffMs < 0L) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_66, new Object[]{"retry.backoff.ms", "long"}));
         }
      } else {
         this.retryBackoffMs = 1000L;
      }

   }

   Object getPartitionKey(Record record, String topic) throws StageException {
      String partitionKey = "";
      if (this.partitionStrategy == PartitionStrategy.EXPRESSION) {
         RecordEL.setRecordInContext(this.partitionVars, record);

         try {
            int p = (Integer)this.partitionEval.eval(this.partitionVars, this.partition, Integer.class);
            if (p < 0 || p >= (Integer)this.topicPartitionMap.get(topic)) {
               throw new StageException(KafkaErrors.KAFKA_56, new Object[]{this.partition, topic, this.topicPartitionMap.get(topic), record.getHeader().getSourceId()});
            }

            partitionKey = Integer.toString(p);
         } catch (ELEvalException var6) {
            throw new StageException(KafkaErrors.KAFKA_54, new Object[]{this.partition, record.getHeader().getSourceId(), var6.toString()});
         }
      } else if (this.partitionStrategy == PartitionStrategy.DEFAULT) {
         RecordEL.setRecordInContext(this.partitionVars, record);

         try {
            partitionKey = (String)this.partitionEval.eval(this.partitionVars, this.partition, String.class);
         } catch (ELEvalException var5) {
            throw new StageException(KafkaErrors.KAFKA_54, new Object[]{this.partition, record.getHeader().getSourceId(), var5.getMessage()});
         }
      }

      return partitionKey;
   }

   private void validateMessageKeyExpression(Stage.Context context, List issues) {
      this.messageKeyVars = context.createELVars();
      if (this.messageKeyFormat == ProducerKeyFormat.STRING) {
         this.messageKeyEval = context.createELEval(this.stringMessageKey, new Class[]{RecordEL.class});
         ELUtils.validateExpression(this.stringMessageKey, context, KafkaDestinationGroups.KAFKA.name(), "conf.stringMessageKey", KafkaErrors.KAFKA_53, issues);
      } else if (this.messageKeyFormat == ProducerKeyFormat.AVRO) {
         this.messageKeyEval = context.createELEval(this.avroMessageKey, new Class[]{RecordEL.class, Base64EL.class, AvroEL.class});
         ELUtils.validateExpression(this.avroMessageKey, context, KafkaDestinationGroups.KAFKA.name(), "conf.avroMessageKey", KafkaErrors.KAFKA_53, issues);
      }

   }

   Object getMessageKey(Record record) throws StageException {
      Object messageKey = null;
      RecordEL.setRecordInContext(this.messageKeyVars, record);
      if (this.messageKeyFormat == ProducerKeyFormat.STRING) {
         try {
            messageKey = this.messageKeyEval.eval(this.messageKeyVars, this.stringMessageKey, String.class);
         } catch (ELEvalException var5) {
            throw new StageException(KafkaErrors.KAFKA_52, new Object[]{this.stringMessageKey, record.getHeader().getSourceId(), var5.getMessage(), var5});
         }
      } else if (this.messageKeyFormat == ProducerKeyFormat.AVRO) {
         try {
            messageKey = this.messageKeyEval.eval(this.messageKeyVars, this.avroMessageKey, GenericRecord.class);
         } catch (ELEvalException var4) {
            throw new StageException(KafkaErrors.KAFKA_52, new Object[]{this.avroMessageKey, record.getHeader().getSourceId(), var4.getMessage(), var4});
         }
      }

      return messageKey;
   }

   String getTopic(Record record) throws StageException {
      String result = this.topic;
      if (this.runtimeTopicResolution) {
         RecordEL.setRecordInContext(this.topicVars, record);

         try {
            result = (String)this.topicEval.eval(this.topicVars, this.topicExpression, String.class);
            if (StringUtils.isEmpty(result)) {
               throw new StageException(KafkaErrors.KAFKA_62, new Object[]{this.topicExpression, record.getHeader().getSourceId()});
            }

            if (!this.allowedTopics.contains(result) && !this.allowAllTopics) {
               throw new StageException(KafkaErrors.KAFKA_65, new Object[]{result, record.getHeader().getSourceId()});
            }

            if (!this.topicPartitionMap.containsKey(result)) {
               if (this.invalidTopicMap.containsKey(result)) {
                  throw (StageException)this.invalidTopicMap.get(result);
               }

               try {
                  Map kafkaConfigs = new HashMap(this.kafkaProducerConfigs);
                  this.kafkaValidationUtil.createTopicIfNotExists(result, kafkaConfigs, this.connectionConfig.connection.metadataBrokerList);
                  int partitionCount = this.kafkaValidationUtil.getPartitionCount(this.connectionConfig.connection.metadataBrokerList, result, kafkaConfigs, this.messageSendMaxRetries, this.retryBackoffMs);
                  this.topicPartitionMap.put(result, partitionCount);
               } catch (StageException var5) {
                  this.invalidTopicMap.put(result, var5);
                  throw var5;
               }
            }

            if (this.topicPartitionMap.keySet().size() % 500 == 0) {
               LOG.warn("Encountered {} different topics while running the pipeline", this.topicPartitionMap.keySet().size());
            }
         } catch (ELEvalException var6) {
            throw new StageException(KafkaErrors.KAFKA_63, new Object[]{this.topicExpression, record.getHeader().getSourceId(), var6.toString()});
         }
      }

      return result;
   }

   SdcKafkaProducer getKafkaProducer() {
      return this.kafkaProducer;
   }

   private void validateAdditionalProperties(String userInfo, List issues, Stage.Context context) {
      Set forbiddenProperties = new HashSet(Arrays.asList("key.serializer", "value.serializer", "schema.registry.url"));
      if (userInfo != null && !userInfo.isEmpty()) {
         forbiddenProperties.addAll(Arrays.asList("basic.auth.user.info", "basic.auth.credentials.source"));
      }

      forbiddenProperties.retainAll(this.kafkaProducerConfigs.keySet());
      if (!forbiddenProperties.isEmpty()) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }

   private void putConfig(String key, String value) {
      if (this.overrideConfigurations || !this.kafkaProducerConfigs.containsKey(key)) {
         this.kafkaProducerConfigs.put(key, value);
      }

   }
}
