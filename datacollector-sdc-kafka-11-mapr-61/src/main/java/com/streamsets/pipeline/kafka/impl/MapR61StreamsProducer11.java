package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.maprstreams.MapRStreamsErrors;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapR61StreamsProducer11 extends KafkaProducer09 {
   private static final Logger LOG = LoggerFactory.getLogger(MapR61StreamsProducer11.class);
   public static final String KEY_SERIALIZER_DEFAULT = "org.apache.kafka.common.serialization.StringSerializer";
   public static final String VALUE_SERIALIZER_DEFAULT = "org.apache.kafka.common.serialization.ByteArraySerializer";
   public static final String RANDOM_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.Mapr61RandomPartitioner";
   public static final String ROUND_ROBIN_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.Mapr61RoundRobinPartitioner";
   public static final String EXPRESSION_PARTITIONER_CLASS = "com.streamsets.pipeline.kafka.impl.Mapr61ExpressionPartitioner";
   public static final String STREAMS_PARTITIONER_CLASS = "streams.partitioner.class";
   private final Map kafkaProducerConfigs;
   private final PartitionStrategy partitionStrategy;

   public MapR61StreamsProducer11(String metadataBrokerList, Map kafkaProducerConfigs, PartitionStrategy partitionStrategy, boolean sendWriteResponse, boolean overrideConfigurations) {
      super(metadataBrokerList, kafkaProducerConfigs, partitionStrategy, sendWriteResponse, overrideConfigurations);
      this.kafkaProducerConfigs = kafkaProducerConfigs;
      this.partitionStrategy = partitionStrategy;
   }

   private void configurePartitionStrategy(Properties props, PartitionStrategy partitionStrategy) {
      if (partitionStrategy == PartitionStrategy.RANDOM) {
         props.put("streams.partitioner.class", "com.streamsets.pipeline.kafka.impl.Mapr61RandomPartitioner");
      } else if (partitionStrategy == PartitionStrategy.ROUND_ROBIN) {
         props.put("streams.partitioner.class", "com.streamsets.pipeline.kafka.impl.Mapr61RoundRobinPartitioner");
      } else if (partitionStrategy == PartitionStrategy.EXPRESSION) {
         props.put("streams.partitioner.class", "com.streamsets.pipeline.kafka.impl.Mapr61ExpressionPartitioner");
      } else if (partitionStrategy == PartitionStrategy.DEFAULT) {
      }

   }

   protected void addUserConfiguredProperties(Map kafkaClientConfigs, Properties props) {
      if (kafkaClientConfigs != null && !kafkaClientConfigs.isEmpty()) {
         kafkaClientConfigs.remove("key.serializer");
         kafkaClientConfigs.remove("value.serializer");
         Iterator var3 = kafkaClientConfigs.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry producerConfig = (Map.Entry)var3.next();
            props.put(producerConfig.getKey(), producerConfig.getValue());
         }
      }

   }

   protected Producer createKafkaProducer() {
      Properties props = new Properties();
      props.put("key.serializer", this.kafkaProducerConfigs.get("key.serializer"));
      props.put("value.serializer", "org.apache.kafka.common.serialization.ByteArraySerializer");
      this.configurePartitionStrategy(props, this.partitionStrategy);
      this.addUserConfiguredProperties(this.kafkaProducerConfigs, props);
      return new KafkaProducer(props);
   }

   protected StageException createWriteException(Exception e) {
      LOG.error(MapRStreamsErrors.MAPRSTREAMS_20.getMessage(), e.toString(), e);
      return new StageException(MapRStreamsErrors.MAPRSTREAMS_20, new Object[]{e.toString(), e});
   }

   protected void validateAdditionalProperties(List issues, Stage.Context context) {
      Set forbiddenProperties = new HashSet(Collections.singletonList("streams.partitioner.class"));
      forbiddenProperties.retainAll(this.kafkaProducerConfigs.keySet());
      if (!this.overrideConfigurations && !forbiddenProperties.isEmpty()) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "conf.kafkaProducerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
