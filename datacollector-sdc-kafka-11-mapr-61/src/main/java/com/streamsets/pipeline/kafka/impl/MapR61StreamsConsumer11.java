package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapR61StreamsConsumer11 extends BaseKafkaConsumer11 {
   private static final boolean AUTO_COMMIT_ENABLED_DEFAULT = false;
   private static final String KEY_DESERIALIZER_DEFAULT = "org.apache.kafka.common.serialization.StringDeserializer";
   private static final String VALUE_DESERIALIZER_DEFAULT = "org.apache.kafka.common.serialization.ByteArrayDeserializer";
   private final Stage.Context context;
   private final String consumerGroup;
   private final Map kafkaConsumerConfigs;
   private final String kafkaAutoOffsetReset;
   private final boolean overrideConfigurations;
   private static final Logger LOG = LoggerFactory.getLogger(MapR61StreamsConsumer11.class);

   public MapR61StreamsConsumer11(String bootStrapServers, String topic, String consumerGroup, Map kafkaConsumerConfigs, Source.Context context, int batchSize, boolean isTimestampEnabled, String kafkaAutoOffsetReset, long timestampToSearchOffsets, boolean overrideConfigurations) {
      super(bootStrapServers != null ? bootStrapServers : "", topic, consumerGroup != null ? consumerGroup : "", kafkaConsumerConfigs, context, batchSize, isTimestampEnabled, kafkaAutoOffsetReset, timestampToSearchOffsets, overrideConfigurations);
      this.consumerGroup = consumerGroup;
      this.context = context;
      this.kafkaConsumerConfigs = kafkaConsumerConfigs;
      this.kafkaAutoOffsetReset = kafkaAutoOffsetReset;
      this.overrideConfigurations = overrideConfigurations;
   }

   protected void validateAutoOffsetReset(List issues) throws StageException {
      if (KafkaAutoOffsetReset.TIMESTAMP.getLabel().equals(this.kafkaAutoOffsetReset)) {
         issues.add(this.context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaAutoOffsetReset", KafkaErrors.KAFKA_76, new Object[0]));
      }

   }

   protected void configureKafkaProperties(Properties props) {
      props.put("group.id", this.consumerGroup);
      props.put("enable.auto.commit", false);
      props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
      props.put("value.deserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer");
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
         if (!this.overrideConfigurations) {
            this.kafkaConsumerConfigs.remove("group.id");
            this.kafkaConsumerConfigs.remove("enable.auto.commit");
            this.kafkaConsumerConfigs.remove("key.deserializer");
            this.kafkaConsumerConfigs.remove("value.deserializer");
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

   protected void validateAdditionalProperties(List issues, Stage.Context context) {
      Set forbiddenProperties = new HashSet(Arrays.asList("group.id", "enable.auto.commit", "auto.offset.reset"));
      forbiddenProperties.retainAll(this.kafkaConsumerConfigs.keySet());
      if (!this.overrideConfigurations && !forbiddenProperties.isEmpty()) {
         issues.add(context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaConsumerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
