package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.Source;
import java.util.Map;

public class ConsumerFactorySettings {
   private final String zookeeperConnect;
   private final String bootstrapServers;
   private final String topic;
   private final int maxWaitTime;
   private final Source.Context context;
   private final Map kafkaConsumerConfigs;
   private final String consumerGroup;
   private final int batchSize;
   private final boolean isTimestampsEnabled;
   private final String kafkaAutoOffsetReset;
   private final long timestampToSearchOffsets;
   private final boolean overrideConfigurations;

   public ConsumerFactorySettings(String zookeeperConnect, String bootstrapServers, String topic, int maxWaitTime, Source.Context context, Map kafkaConsumerConfigs, String consumerGroup, int batchSize, boolean isTimestampsEnabled, String kafkaAutoOffsetReset, long timestampToSearchOffsets, boolean overrideConfigurations) {
      this.zookeeperConnect = zookeeperConnect;
      this.bootstrapServers = bootstrapServers;
      this.topic = topic;
      this.maxWaitTime = maxWaitTime;
      this.context = context;
      this.kafkaConsumerConfigs = kafkaConsumerConfigs;
      this.consumerGroup = consumerGroup;
      this.batchSize = batchSize;
      this.isTimestampsEnabled = isTimestampsEnabled;
      this.kafkaAutoOffsetReset = kafkaAutoOffsetReset;
      this.timestampToSearchOffsets = timestampToSearchOffsets;
      this.overrideConfigurations = overrideConfigurations;
   }

   public String getBootstrapServers() {
      return this.bootstrapServers;
   }

   public String getTopic() {
      return this.topic;
   }

   public int getMaxWaitTime() {
      return this.maxWaitTime;
   }

   public Source.Context getContext() {
      return this.context;
   }

   public Map getKafkaConsumerConfigs() {
      return this.kafkaConsumerConfigs;
   }

   public String getConsumerGroup() {
      return this.consumerGroup;
   }

   public String getZookeeperConnect() {
      return this.zookeeperConnect;
   }

   public int getBatchSize() {
      return this.batchSize;
   }

   public boolean isTimestampsEnabled() {
      return this.isTimestampsEnabled;
   }

   public String getKafkaAutoOffsetReset() {
      return this.kafkaAutoOffsetReset;
   }

   public long getTimestampToSearchOffsets() {
      return this.timestampToSearchOffsets;
   }

   public boolean getOverrideConfigurations() {
      return this.overrideConfigurations;
   }
}
