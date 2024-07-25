package com.streamsets.pipeline.stage.destination.maprstreams;

import com.streamsets.pipeline.api.ConfigDef;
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
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import com.streamsets.pipeline.kafka.api.ProducerFactorySettings;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducer;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.maprstreams.MapRStreamsErrors;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapRStreamsTargetConfig {
   private static final Logger LOG = LoggerFactory.getLogger(MapRStreamsTargetConfig.class);
   private static final int TOPIC_WARN_SIZE = 500;
   public static final String KAFKA_CONFIG_BEAN_PREFIX = "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Runtime Topic Resolution",
      description = "Select topic at runtime based on the field values in the record",
      displayPosition = 15,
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
      description = "Use format /<path to and name of the stream>:<name of topic>",
      displayPosition = 25,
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
      description = "Generates a single message with all records in the batch",
      displayPosition = 50,
      group = "#0"
   )
   public boolean singleMessagePerBatch;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "MapR Streams Configuration",
      description = "Additional properties to pass to the underlying Kafka producer. Specify supported Kafka Producer properties and MapR Streams properties for Producer.",
      displayPosition = 60,
      group = "#0"
   )
   public Map<String, String> kafkaProducerConfigs;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Override Stage Configurations",
      description = "Enables overriding stage properties with Kafka Configuration properties",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean overrideConfigurations = false;
   private SdcKafkaProducer kafkaProducer;
   private SdcKafkaValidationUtil kafkaValidationUtil;
   private ELEval partitionEval;
   private ELVars partitionVars;
   private ELEval topicEval;
   private ELVars topicVars;
   private Set allowedTopics;
   private boolean allowAllTopics;
   private Map topicPartitionMap;
   private Map invalidTopicMap;

   public void init(Stage.Context context, DataFormat dataFormat, List issues) {
      this.topicPartitionMap = new HashMap();
      this.allowedTopics = new HashSet();
      this.invalidTopicMap = new HashMap();
      this.allowAllTopics = false;
      this.kafkaValidationUtil = SdcKafkaValidationUtilFactory.getInstance().create(false);
      boolean validateTopicExists = !this.runtimeTopicResolution;
      if (this.runtimeTopicResolution) {
         if (this.topicExpression == null || this.topicExpression.trim().isEmpty()) {
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.topicExpression", KafkaErrors.KAFKA_05, new Object[0]));
         }

         this.validateTopicExpression(context, issues);
         this.validateTopicWhiteList(context, issues, null);
      } else {
         if (this.topic.startsWith("${")) {
            this.topicEval = context.createELEval("topic");
            this.topicVars = context.createELVars();

            try {
               this.topic = (String)this.topicEval.eval(this.topicVars, this.topic, String.class);
            } catch (Exception var8) {
               validateTopicExists = false;
               issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.topic", KafkaErrors.KAFKA_61, new Object[]{this.topic, var8.toString(), var8}));
            }
         }

         if (issues.isEmpty() && validateTopicExists) {
            this.validateTopicExistence(context, issues, this.topic);
         }
      }

      this.validatePartitionExpression(context, issues);
      if (issues.isEmpty()) {
         ProducerFactorySettings settings = new ProducerFactorySettings((Map)(this.kafkaProducerConfigs == null ? Collections.emptyMap() : new HashMap(this.kafkaProducerConfigs)), this.partitionStrategy, null, dataFormat, false, this.overrideConfigurations);
         this.kafkaProducer = SdcKafkaProducerFactory.create(settings).create();

         try {
            this.kafkaProducer.init();
         } catch (StageException var7) {
            issues.add(context.createConfigIssue(null, null, var7.getErrorCode(), var7.getParams()));
         }
      }

   }

   public void destroy() {
      if (this.kafkaProducer != null) {
         this.kafkaProducer.destroy();
      }

   }

   private void validatePartitionExpression(Stage.Context context, List issues) {
      if (this.partitionStrategy == PartitionStrategy.EXPRESSION || this.partitionStrategy == PartitionStrategy.DEFAULT) {
         this.partitionEval = context.createELEval("partition");
         this.partitionVars = context.createELVars();
         ELUtils.validateExpression(this.partition, context, KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.partition", KafkaErrors.KAFKA_57, issues);
      }

   }

   private void validateTopicExpression(Stage.Context context, List issues) {
      this.topicEval = context.createELEval("topicExpression");
      this.topicVars = context.createELVars();
      ELUtils.validateExpression(this.topicExpression, context, KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.topicExpression", KafkaErrors.KAFKA_61, issues);
   }

   private void validateTopicExistence(Stage.Context context, List issues, String topic) {
      boolean valid = this.kafkaValidationUtil.validateTopicExistence(context, KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.topic", null, null, topic, (Map)(this.kafkaProducerConfigs == null ? Collections.emptyMap() : new HashMap(this.kafkaProducerConfigs)), issues, true);
      if (valid) {
         try {
            int partitionCount = this.kafkaValidationUtil.getPartitionCount(null, topic, (Map)(this.kafkaProducerConfigs == null ? Collections.emptyMap() : new HashMap(this.kafkaProducerConfigs)), 0, 0L);
            if (partitionCount != -1) {
               this.allowedTopics.add(topic);
               this.topicPartitionMap.put(topic, partitionCount);
            }
         } catch (Exception var6) {
            LOG.error(Utils.format(MapRStreamsErrors.MAPRSTREAMS_01.getMessage(), new Object[]{topic, var6.toString()}));
            issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "topic", MapRStreamsErrors.MAPRSTREAMS_01, new Object[]{topic, var6.toString(), var6}));
         }
      }

   }

   private void validateTopicWhiteList(Stage.Context context, List issues, List kafkaBrokers) {
      if (this.topicWhiteList != null && !this.topicWhiteList.isEmpty()) {
         if (this.topicWhiteList.equals("*")) {
            this.allowAllTopics = true;
         } else {
            String[] topics = this.topicWhiteList.split(",");
            String[] var5 = topics;
            int var6 = topics.length;

            for(int var7 = 0; var7 < var6; ++var7) {
               String t = var5[var7];
               t = t.trim();
               this.validateTopicExistence(context, issues, t);
            }
         }
      } else {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.topicWhiteList", KafkaErrors.KAFKA_64, new Object[0]));
      }

   }

   String getPartitionKey(Record record, String topic) throws StageException {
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

   String getTopic(Record record) throws StageException {
      String result = this.topic;
      if (this.runtimeTopicResolution) {
         RecordEL.setRecordInContext(this.topicVars, record);

         try {
            result = (String)this.topicEval.eval(this.topicVars, this.topicExpression, String.class);
            if (result == null || result.isEmpty()) {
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
                  Map kafkaConfigs = this.kafkaProducerConfigs == null ? Collections.emptyMap() : new HashMap(this.kafkaProducerConfigs);
                  this.kafkaValidationUtil.createTopicIfNotExists(result, (Map)kafkaConfigs, null);
                  int partitionCount = this.kafkaValidationUtil.getPartitionCount(null, result, (Map)kafkaConfigs, 0, 0L);
                  this.topicPartitionMap.put(result, partitionCount);
               } catch (StageException var5) {
                  this.invalidTopicMap.put(result, var5);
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
}
