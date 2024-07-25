package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.kafka.api.MessageAndOffset;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaConsumer09 extends BaseKafkaConsumer09 {
   private static final boolean AUTO_COMMIT_ENABLED_DEFAULT = false;
   protected static final String KAFKA_CONFIGS = "kafkaConsumerConfigs";
   private static final Logger LOG = LoggerFactory.getLogger(KafkaConsumer09.class);
   private final Stage.Context context;
   private final String bootStrapServers;
   private final String consumerGroup;
   private final Map kafkaConsumerConfigs;
   private final boolean isTimestampsEnabled;
   protected String kafkaAutoOffsetReset;
   private final boolean overrideConfigurations;

   public KafkaConsumer09(String bootStrapServers, String topic, String consumerGroup, Map kafkaConsumerConfigs, Source.Context context, int batchSize, boolean isTimestampsEnabled, String kafkaAutoOffsetReset, boolean overrideConfigurations) {
      super(topic, context, batchSize);
      this.bootStrapServers = bootStrapServers;
      this.consumerGroup = consumerGroup;
      this.context = context;
      this.kafkaConsumerConfigs = kafkaConsumerConfigs;
      this.isTimestampsEnabled = isTimestampsEnabled;
      this.kafkaAutoOffsetReset = kafkaAutoOffsetReset;
      this.overrideConfigurations = overrideConfigurations;
   }

   boolean isTimestampSupported() {
      return false;
   }

   boolean isTimestampEnabled() {
      return this.isTimestampsEnabled;
   }

   MessageAndOffset getMessageAndOffset(ConsumerRecord message, boolean isEnabled) {
      return new MessageAndOffset(message.key(), message.value(), message.offset(), message.partition());
   }

   protected void validateAutoOffsetReset(List issues) throws StageException {
      if (KafkaAutoOffsetReset.TIMESTAMP.name().equals(this.kafkaAutoOffsetReset)) {
         issues.add(this.context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaAutoOffsetReset", KafkaErrors.KAFKA_76, new Object[0]));
      }

   }

   protected void configureKafkaProperties(Properties props) {
      props.put("bootstrap.servers", this.bootStrapServers);
      props.put("group.id", this.consumerGroup);
      props.put("enable.auto.commit", false);
      props.put("auto.offset.reset", this.kafkaAutoOffsetReset.toLowerCase());
      if (this.context.isPreview()) {
         props.setProperty("auto.offset.reset", "earliest");
      }

      this.addUserConfiguredProperties(props);
   }

   protected void handlePartitionsForException(List issues, Stage.Context context, KafkaException e) {
      issues.add(context.createConfigIssue(null, null, KafkaErrors.KAFKA_10, new Object[]{e.toString()}));
   }

   protected StageException createReadException(Exception e) {
      LOG.error(KafkaErrors.KAFKA_29.getMessage(), e.toString(), e);
      return new StageException(KafkaErrors.KAFKA_29, new Object[]{e.toString(), e});
   }

   private void addUserConfiguredProperties(Properties props) {
      if (this.kafkaConsumerConfigs != null && !this.kafkaConsumerConfigs.isEmpty()) {
         this.kafkaConsumerConfigs.remove("enable.auto.commit");
         if (!this.overrideConfigurations) {
            this.kafkaConsumerConfigs.remove("bootstrap.servers");
            this.kafkaConsumerConfigs.remove("group.id");
            this.kafkaConsumerConfigs.remove("auto.offset.reset");
         }

         if (this.context.isPreview()) {
            this.kafkaConsumerConfigs.remove("auto.offset.reset");
         }

         Iterator var2 = this.kafkaConsumerConfigs.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry producerConfig = (Map.Entry)var2.next();
            props.put(producerConfig.getKey(), producerConfig.getValue());
         }
      }

   }

   public void validate(List issues, Stage.Context context) {
      this.validateAdditionalProperties(issues, context);
      super.validate(issues, context);
   }

   protected void validateAdditionalProperties(List issues, Stage.Context context) {
      Set forbiddenProperties = new HashSet(Arrays.asList("bootstrap.servers", "group.id", "auto.offset.reset"));
      forbiddenProperties.retainAll(this.kafkaConsumerConfigs.keySet());
      if (!this.overrideConfigurations && !forbiddenProperties.isEmpty()) {
         issues.add(context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaConsumerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
