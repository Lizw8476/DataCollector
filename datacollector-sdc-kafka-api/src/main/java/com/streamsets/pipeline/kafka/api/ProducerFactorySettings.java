package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.config.DataFormat;
import java.util.Map;

public class ProducerFactorySettings {
   private final Map kafkaProducerConfigs;
   private final PartitionStrategy partitionStrategy;
   private final String metadataBrokerList;
   private final DataFormat dataFormat;
   private final boolean sendWriteResponse;
   private final boolean overrideConfigurations;

   public ProducerFactorySettings(Map kafkaProducerConfigs, PartitionStrategy partitionStrategy, String metadataBrokerList, DataFormat dataFormat, boolean sendWriteResponse, boolean overrideConfigurations) {
      this.kafkaProducerConfigs = kafkaProducerConfigs;
      this.partitionStrategy = partitionStrategy;
      this.metadataBrokerList = metadataBrokerList;
      this.dataFormat = dataFormat;
      this.sendWriteResponse = sendWriteResponse;
      this.overrideConfigurations = overrideConfigurations;
   }

   public Map getKafkaProducerConfigs() {
      return this.kafkaProducerConfigs;
   }

   public PartitionStrategy getPartitionStrategy() {
      return this.partitionStrategy;
   }

   public String getMetadataBrokerList() {
      return this.metadataBrokerList;
   }

   public DataFormat getDataFormat() {
      return this.dataFormat;
   }

   public boolean isSendWriteResponse() {
      return this.sendWriteResponse;
   }

   public boolean getOverrideConfigurations() {
      return this.overrideConfigurations;
   }
}
