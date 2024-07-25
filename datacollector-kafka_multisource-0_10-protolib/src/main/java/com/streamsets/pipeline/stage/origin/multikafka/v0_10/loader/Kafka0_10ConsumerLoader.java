package com.streamsets.pipeline.stage.origin.multikafka.v0_10.loader;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.TopicSubscriptionType;
import com.streamsets.pipeline.stage.origin.multikafka.MultiSdcKafkaConsumer;
import com.streamsets.pipeline.stage.origin.multikafka.loader.KafkaConsumerLoader;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.consumer.OffsetAndTimestamp;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Kafka0_10ConsumerLoader extends KafkaConsumerLoader {
   private static final Logger LOG = LoggerFactory.getLogger(Kafka0_10ConsumerLoader.class);
   private long timestampToSearchOffsets;

   protected void validateConsumerConfiguration(Properties properties, Stage.Context context, KafkaAutoOffsetReset kafkaAutoOffsetReset, long timestampToSearchOffsets, TopicSubscriptionType topicSubscriptionType, List topicList, String topicPattern) {
      if (!context.isPreview()) {
         if (kafkaAutoOffsetReset == KafkaAutoOffsetReset.TIMESTAMP) {
            this.timestampToSearchOffsets = timestampToSearchOffsets;
            Properties auxiliaryKafkaConsumerProperties = (Properties)properties.clone();
            auxiliaryKafkaConsumerProperties.put("auto.offset.reset", OffsetResetStrategy.NONE.name().toLowerCase());
            auxiliaryKafkaConsumerProperties.put("enable.auto.commit", "false");
            KafkaConsumer kafkaAuxiliaryConsumer = new KafkaConsumer(auxiliaryKafkaConsumerProperties);

            try {
               Iterator var11;
               String topic;
               if (topicSubscriptionType.equals(TopicSubscriptionType.PATTERN)) {
                  var11 = kafkaAuxiliaryConsumer.listTopics().keySet().iterator();

                  while(var11.hasNext()) {
                     topic = (String)var11.next();
                     if (topic.matches(topicPattern)) {
                        topicList.add(topic);
                     }
                  }
               }

               var11 = topicList.iterator();

               while(var11.hasNext()) {
                  topic = (String)var11.next();
                  if (this.firstConnection(topic, kafkaAuxiliaryConsumer)) {
                     this.setOffsetsByTimestamp(topic, kafkaAuxiliaryConsumer);
                  }
               }
            } catch (Throwable var14) {
               try {
                  kafkaAuxiliaryConsumer.close();
               } catch (Throwable var13) {
                  var14.addSuppressed(var13);
               }

               throw var14;
            }

            kafkaAuxiliaryConsumer.close();
            properties.put("auto.offset.reset", KafkaAutoOffsetReset.EARLIEST.getLabel().toLowerCase());
         } else {
            properties.put("auto.offset.reset", kafkaAutoOffsetReset.name().toLowerCase());
         }
      }

   }

   protected MultiSdcKafkaConsumer createConsumerInternal(Properties properties) {
      return new WrapperKafkaConsumer(new KafkaConsumer(properties));
   }

   private boolean firstConnection(String topic, KafkaConsumer kafkaAuxiliaryConsumer) {
      LOG.debug("Checking first connection for Topic {}", topic);
      if (topic != null && !topic.isEmpty()) {
         List partitionInfoList = kafkaAuxiliaryConsumer.partitionsFor(topic);
         Iterator var4 = partitionInfoList.iterator();

         while(var4.hasNext()) {
            PartitionInfo partitionInfo = (PartitionInfo)var4.next();
            if (partitionInfo != null) {
               TopicPartition topicPartition = new TopicPartition(topic, partitionInfo.partition());

               try {
                  OffsetAndMetadata offsetAndMetadata = kafkaAuxiliaryConsumer.committed(topicPartition);
                  if (offsetAndMetadata != null) {
                     LOG.debug("Offset defined for Topic {} , partition {}", topic, topicPartition.partition());
                     kafkaAuxiliaryConsumer.close();
                     return false;
                  }
               } catch (Exception var8) {
                  LOG.error(KafkaErrors.KAFKA_30.getMessage(), var8.toString(), var8);
                  throw new StageException(KafkaErrors.KAFKA_30, new Object[]{var8.toString(), var8});
               }
            }
         }
      }

      return true;
   }

   private void setOffsetsByTimestamp(String topic, KafkaConsumer kafkaAuxiliaryConsumer) {
      List partitionInfoList = kafkaAuxiliaryConsumer.partitionsFor(topic);
      if (partitionInfoList != null) {
         Map partitionsAndTimestampMap = (Map)partitionInfoList.stream().map((e) -> {
            return new TopicPartition(topic, e.partition());
         }).collect(Collectors.toMap((e) -> {
            return e;
         }, (e) -> {
            return this.timestampToSearchOffsets;
         }));
         if (!partitionsAndTimestampMap.isEmpty()) {
            Map partitionsOffsets = kafkaAuxiliaryConsumer.offsetsForTimes(partitionsAndTimestampMap);
            if (partitionsOffsets != null && !partitionsOffsets.isEmpty()) {
               Map offsetsToCommit = (Map)partitionsOffsets.entrySet().stream().filter((entry) -> {
                  return entry.getKey() != null && entry.getValue() != null;
               }).collect(Collectors.toMap(Map.Entry::getKey, (entry) -> {
                  return new OffsetAndMetadata(((OffsetAndTimestamp)entry.getValue()).offset());
               }));
               if (!offsetsToCommit.isEmpty()) {
                  kafkaAuxiliaryConsumer.commitSync(offsetsToCommit);
               }
            }
         }
      }

   }

   protected static class WrapperKafkaConsumer implements MultiSdcKafkaConsumer {
      private final Consumer delegate;

      public WrapperKafkaConsumer(Consumer consumer) {
         this.delegate = consumer;
      }

      public void subscribe(List topics) {
         this.delegate.subscribe(topics);
      }

      public void subscribe(Pattern pattern) {
         this.delegate.subscribe(pattern, new ConsumerRebalanceListener() {
            public void onPartitionsRevoked(Collection collection) {
               Iterator var2 = collection.iterator();

               while(var2.hasNext()) {
                  TopicPartition topicPartition = (TopicPartition)var2.next();
                  Kafka0_10ConsumerLoader.LOG.warn("Partition revoked while trying to subscribe to {}", topicPartition.topic());
               }

            }

            public void onPartitionsAssigned(Collection collection) {
               Iterator var2 = collection.iterator();

               while(var2.hasNext()) {
                  TopicPartition topicPartition = (TopicPartition)var2.next();
                  Kafka0_10ConsumerLoader.LOG.debug("Partition assigned to topic {}", topicPartition.topic());
               }

            }
         });
      }

      public ConsumerRecords poll(long timeout) {
         return this.delegate.poll(timeout);
      }

      public void unsubscribe() {
         this.delegate.unsubscribe();
      }

      public void close() {
         this.delegate.close();
      }

      public void commitSync(Map offsetsMap) {
         this.delegate.commitSync(offsetsMap);
      }

      public void addHeaders(Record record, ConsumerRecord message) {
      }
   }
}
