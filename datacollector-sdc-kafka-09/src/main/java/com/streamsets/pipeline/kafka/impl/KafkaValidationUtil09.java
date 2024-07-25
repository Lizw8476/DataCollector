package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import com.streamsets.pipeline.lib.kafka.BaseKafkaValidationUtil;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaValidationUtil09 extends BaseKafkaValidationUtil implements SdcKafkaValidationUtil {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaValidationUtil09.class);
   private static final String KAFKA_VERSION = "0.9";
   public static final String KAFKA_CONFIG_BEAN_PREFIX = "kafkaConfigBean.kafkaConfig.";
   private final boolean overrideConfigurations;

   KafkaValidationUtil09(boolean overrideConfigurations) {
      this.overrideConfigurations = overrideConfigurations;
   }

   public String getVersion() {
      return "0.9";
   }

   public int getPartitionCount(String metadataBrokerList, String topic, Map kafkaClientConfigs, int messageSendMaxRetries, long retryBackoffMs) throws StageException {
      int partitionCount = -1;
      Consumer kafkaConsumer = null;

      try {
         kafkaConsumer = this.createTopicMetadataClient(metadataBrokerList, kafkaClientConfigs);
         List partitionInfoList = kafkaConsumer.partitionsFor(topic);
         if (partitionInfoList != null) {
            partitionCount = partitionInfoList.size();
         }
      } catch (KafkaException var13) {
         LOG.error(KafkaErrors.KAFKA_41.getMessage(), new Object[]{topic, var13.toString(), var13});
         throw new StageException(KafkaErrors.KAFKA_41, new Object[]{topic, var13.toString()});
      } finally {
         if (kafkaConsumer != null) {
            kafkaConsumer.close();
         }

      }

      return partitionCount;
   }

   public boolean validateTopicExistence(Stage.Context context, String groupName, String configName, List kafkaBrokers, String metadataBrokerList, String topic, Map kafkaClientConfigs, List issues, boolean producer) {
      boolean valid = true;
      if (topic != null && !topic.isEmpty()) {
         Consumer kafkaConsumer = null;

         try {
            kafkaConsumer = this.createTopicMetadataClient(metadataBrokerList, kafkaClientConfigs);
            List partitionInfos = kafkaConsumer.partitionsFor(topic);
            if (null == partitionInfos || partitionInfos.isEmpty()) {
               issues.add(context.createConfigIssue(groupName, "kafkaConfigBean.kafkaConfig.topic", KafkaErrors.KAFKA_03, new Object[]{topic, metadataBrokerList}));
               valid = false;
            }
         } catch (KafkaException var17) {
            LOG.error(KafkaErrors.KAFKA_68.getMessage(), new Object[]{topic, metadataBrokerList, var17.toString(), var17});
            issues.add(context.createConfigIssue(groupName, configName, KafkaErrors.KAFKA_68, new Object[]{topic, metadataBrokerList, var17.toString()}));
            valid = false;
         } finally {
            if (kafkaConsumer != null) {
               kafkaConsumer.close();
            }

         }
      } else {
         issues.add(context.createConfigIssue(groupName, configName, KafkaErrors.KAFKA_05, new Object[0]));
         valid = false;
      }

      return valid;
   }

   public void createTopicIfNotExists(String topic, Map kafkaClientConfigs, String metadataBrokerList) throws StageException {
      Producer kafkaProducer = this.createProducerTopicMetadataClient(metadataBrokerList, kafkaClientConfigs);
      kafkaProducer.partitionsFor(topic);
      kafkaProducer.close();
   }

   private Consumer createTopicMetadataClient(String metadataBrokerList, Map kafkaClientConfigs) {
      Properties props = new Properties();
      props.put("bootstrap.servers", metadataBrokerList);
      props.put("group.id", "sdcTopicMetadataClient");
      props.put("enable.auto.commit", "false");
      props.put("auto.commit.interval.ms", "1000");
      props.put("session.timeout.ms", "30000");
      props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
      props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
      this.addUserConfiguredProperties(kafkaClientConfigs, props);
      return new KafkaConsumer(props);
   }

   private Producer createProducerTopicMetadataClient(String metadataBrokerList, Map kafkaClientConfigs) {
      Properties props = new Properties();
      props.put("bootstrap.servers", metadataBrokerList);
      props.put("client.id", "topicMetadataClient");
      props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
      props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
      if (kafkaClientConfigs != null && kafkaClientConfigs.containsKey("max.block.ms")) {
         props.put("max.block.ms", kafkaClientConfigs.get("max.block.ms"));
      } else {
         props.put("max.block.ms", 60000);
      }

      this.addUserConfiguredProperties(kafkaClientConfigs, props);
      return new KafkaProducer(props);
   }

   private void addUserConfiguredProperties(Map kafkaClientConfigs, Properties props) {
      if (kafkaClientConfigs != null && !kafkaClientConfigs.isEmpty()) {
         kafkaClientConfigs.remove("key.serializer");
         kafkaClientConfigs.remove("value.serializer");
         if (!this.overrideConfigurations) {
            kafkaClientConfigs.remove("bootstrap.servers");
         }

         Iterator var3 = kafkaClientConfigs.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry producerConfig = (Map.Entry)var3.next();
            props.put(producerConfig.getKey(), producerConfig.getValue());
         }
      }

   }
}
