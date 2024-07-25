package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Source;
import java.util.Map;

public class KafkaConsumer1_0 extends BaseKafkaConsumer11 {
   public KafkaConsumer1_0(String bootStrapServers, String topic, String consumerGroup, Map kafkaConsumerConfigs, Source.Context context, int batchSize, boolean isTimestampEnabled, String kafkaAutoOffsetReset, long timestampToSearchOffsets, boolean overrideConfigurations) {
      super(bootStrapServers, topic, consumerGroup, kafkaConsumerConfigs, context, batchSize, isTimestampEnabled, kafkaAutoOffsetReset, timestampToSearchOffsets, overrideConfigurations);
   }
}
