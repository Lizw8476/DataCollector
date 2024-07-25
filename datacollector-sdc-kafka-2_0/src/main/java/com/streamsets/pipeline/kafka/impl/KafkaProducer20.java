package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import java.util.Map;
import java.util.Properties;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaProducer20 extends KafkaProducer1_0 {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaProducer09.class);
   public static final String ACKS_DEFAULT = "1";
   public static final String RANDOM_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.RandomPartitioner";
   public static final String ROUND_ROBIN_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.RoundRobinPartitioner";
   public static final String EXPRESSION_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.ExpressionPartitioner20";
   private final String metadataBrokerList;
   private final Map kafkaProducerConfigs;
   private final PartitionStrategy partitionStrategy;

   public KafkaProducer20(String metadataBrokerList, Map kafkaProducerConfigs, PartitionStrategy partitionStrategy, boolean sendWriteResponse, boolean overrideConfigurations) {
      super(metadataBrokerList, kafkaProducerConfigs, partitionStrategy, sendWriteResponse, overrideConfigurations);
      this.metadataBrokerList = metadataBrokerList;
      this.kafkaProducerConfigs = kafkaProducerConfigs;
      this.partitionStrategy = partitionStrategy;
   }

   protected Producer createKafkaProducer() {
      Properties props = new Properties();
      props.put("bootstrap.servers", this.metadataBrokerList);
      props.put("acks", "1");
      props.put("key.serializer", this.kafkaProducerConfigs.get("key.serializer"));
      props.put("value.serializer", ByteArraySerializer.class);
      this.configurePartitionStrategy(props, this.partitionStrategy);
      this.addUserConfiguredProperties(this.kafkaProducerConfigs, props);
      return new KafkaProducer(props);
   }

   private void configurePartitionStrategy(Properties props, PartitionStrategy partitionStrategy) {
      if (partitionStrategy == PartitionStrategy.RANDOM) {
         props.put("partitioner.class", "com.streamsets.pipeline.kafka.impl.RandomPartitioner");
      } else if (partitionStrategy == PartitionStrategy.ROUND_ROBIN) {
         props.put("partitioner.class", "com.streamsets.pipeline.kafka.impl.RoundRobinPartitioner");
      } else if (partitionStrategy == PartitionStrategy.EXPRESSION) {
         props.put("partitioner.class", "com.streamsets.pipeline.kafka.impl.ExpressionPartitioner20");
      } else if (partitionStrategy == PartitionStrategy.DEFAULT) {
      }

   }
}
