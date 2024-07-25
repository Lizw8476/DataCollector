package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaProducer09 extends BaseKafkaProducer09 {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaProducer09.class);
   public static final String ACKS_DEFAULT = "1";
   public static final String RANDOM_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.RandomPartitioner";
   public static final String ROUND_ROBIN_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.RoundRobinPartitioner";
   public static final String EXPRESSION_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.ExpressionPartitioner";
   protected static final String KAFKA_CONFIG_BEAN_PREFIX = "conf.";
   protected static final String KAFKA_CONFIGS = "kafkaProducerConfigs";
   private final String metadataBrokerList;
   private final Map kafkaProducerConfigs;
   private final PartitionStrategy partitionStrategy;
   protected final boolean overrideConfigurations;

   public KafkaProducer09(String metadataBrokerList, Map kafkaProducerConfigs, PartitionStrategy partitionStrategy, boolean sendWriteResponse, boolean overrideConfigurations) {
      super(sendWriteResponse);
      this.metadataBrokerList = metadataBrokerList;
      this.kafkaProducerConfigs = kafkaProducerConfigs;
      this.partitionStrategy = partitionStrategy;
      this.overrideConfigurations = overrideConfigurations;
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

   protected StageException createWriteException(Exception e) {
      LOG.error(KafkaErrors.KAFKA_50.getMessage(), e.toString(), e);
      return new StageException(KafkaErrors.KAFKA_50, new Object[]{e.toString(), e});
   }

   private void configurePartitionStrategy(Properties props, PartitionStrategy partitionStrategy) {
      if (partitionStrategy == PartitionStrategy.RANDOM) {
         props.put("partitioner.class", "com.streamsets.pipeline.kafka.impl.RandomPartitioner");
      } else if (partitionStrategy == PartitionStrategy.ROUND_ROBIN) {
         props.put("partitioner.class", "com.streamsets.pipeline.kafka.impl.RoundRobinPartitioner");
      } else if (partitionStrategy == PartitionStrategy.EXPRESSION) {
         props.put("partitioner.class", "com.streamsets.pipeline.kafka.impl.ExpressionPartitioner");
      } else if (partitionStrategy == PartitionStrategy.DEFAULT) {
      }

   }

   public void validate(List issues, Stage.Context context) {
      this.validateAdditionalProperties(issues, context);
   }

   protected void addUserConfiguredProperties(Map kafkaClientConfigs, Properties props) {
      if (kafkaClientConfigs != null && !kafkaClientConfigs.isEmpty()) {
         if (!this.overrideConfigurations) {
            kafkaClientConfigs.remove("bootstrap.servers");
            kafkaClientConfigs.remove("partitioner.class");
         }

         Iterator var3 = kafkaClientConfigs.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry producerConfig = (Map.Entry)var3.next();
            props.put(producerConfig.getKey(), producerConfig.getValue());
         }
      }

   }

   protected void validateAdditionalProperties(List issues, Stage.Context context) {
      Set forbiddenProperties = new HashSet(Arrays.asList("bootstrap.servers", "partitioner.class"));
      forbiddenProperties.retainAll(this.kafkaProducerConfigs.keySet());
      if (!this.overrideConfigurations && !forbiddenProperties.isEmpty()) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
