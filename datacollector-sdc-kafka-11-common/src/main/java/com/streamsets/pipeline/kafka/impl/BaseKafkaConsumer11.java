package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.MessageAndOffset;
import com.streamsets.pipeline.kafka.api.MessageAndOffsetWithTimestamp;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.consumer.OffsetAndTimestamp;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.record.TimestampType;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseKafkaConsumer11 extends KafkaConsumer09 {
   private static final Logger LOG = LoggerFactory.getLogger(BaseKafkaConsumer11.class);
   private final long timestampToSearchOffsets;
   private final Properties auxiliaryKafkaConsumerProperties;

   public BaseKafkaConsumer11(String bootStrapServers, String topic, String consumerGroup, Map kafkaConsumerConfigs, Source.Context context, int batchSize, boolean isTimestampsEnabled, String kafkaAutoOffsetReset, long timestampToSearchOffsets, boolean overrideConfigurations) {
      super(bootStrapServers, topic, consumerGroup, kafkaConsumerConfigs, context, batchSize, isTimestampsEnabled, kafkaAutoOffsetReset, overrideConfigurations);
      this.timestampToSearchOffsets = timestampToSearchOffsets;
      this.auxiliaryKafkaConsumerProperties = new Properties();
      if (!overrideConfigurations && kafkaConsumerConfigs != null && !kafkaConsumerConfigs.isEmpty()) {
         this.auxiliaryKafkaConsumerProperties.putAll(kafkaConsumerConfigs);
      }

      this.auxiliaryKafkaConsumerProperties.put("group.id", consumerGroup);
      this.auxiliaryKafkaConsumerProperties.put("auto.offset.reset", OffsetResetStrategy.NONE.name().toLowerCase());
      this.auxiliaryKafkaConsumerProperties.put("bootstrap.servers", bootStrapServers);
      this.auxiliaryKafkaConsumerProperties.put("enable.auto.commit", "false");
      this.auxiliaryKafkaConsumerProperties.put("key.deserializer", StringDeserializer.class.getName());
      this.auxiliaryKafkaConsumerProperties.put("value.deserializer", StringDeserializer.class.getName());
      if (overrideConfigurations && kafkaConsumerConfigs != null && !kafkaConsumerConfigs.isEmpty()) {
         this.auxiliaryKafkaConsumerProperties.putAll(kafkaConsumerConfigs);
      }

   }

   protected void subscribeConsumer() {
      this.kafkaConsumer.subscribe(Collections.singletonList(this.topic), this);
   }

   MessageAndOffset getMessageAndOffset(ConsumerRecord message, boolean isEnabled) {
      Object messageAndOffset;
      if (message.timestampType() != TimestampType.NO_TIMESTAMP_TYPE && message.timestamp() > 0L && isEnabled) {
         messageAndOffset = new MessageAndOffsetWithTimestamp(message.key(), message.value(), message.offset(), message.partition(), message.timestamp(), message.timestampType().toString());
      } else {
         messageAndOffset = new MessageAndOffset(message.key(), message.value(), message.offset(), message.partition());
      }

      return (MessageAndOffset)messageAndOffset;
   }

   protected boolean isTimestampSupported() {
      return true;
   }

   protected void validateAutoOffsetReset(List issues) throws StageException {
      if (KafkaAutoOffsetReset.TIMESTAMP.name().equals(this.kafkaAutoOffsetReset)) {
         if (this.firstConnection()) {
            this.setOffsetsByTimestamp();
         }

         this.kafkaAutoOffsetReset = KafkaAutoOffsetReset.EARLIEST.name().toLowerCase();
      }

   }

   private boolean firstConnection() throws StageException {
      Consumer kafkaAuxiliaryConsumer = new KafkaConsumer(this.auxiliaryKafkaConsumerProperties);

      boolean var7;
      label40: {
         try {
            List partitionInfoList = kafkaAuxiliaryConsumer.partitionsFor(this.topic);
            Iterator var3 = partitionInfoList.iterator();

            while(var3.hasNext()) {
               PartitionInfo partitionInfo = (PartitionInfo)var3.next();
               TopicPartition topicPartition = new TopicPartition(this.topic, partitionInfo.partition());

               try {
                  OffsetAndMetadata offsetAndMetadata = kafkaAuxiliaryConsumer.committed(topicPartition);
                  if (offsetAndMetadata != null) {
                     LOG.debug("Offset defined for partition {}", topicPartition.partition());
                     kafkaAuxiliaryConsumer.close();
                     var7 = false;
                     break label40;
                  }
               } catch (Exception var9) {
                  LOG.error(KafkaErrors.KAFKA_30.getMessage(), var9.toString(), var9);
                  throw new StageException(KafkaErrors.KAFKA_30, new Object[]{var9.toString(), var9});
               }
            }
         } catch (Throwable var10) {
            try {
               kafkaAuxiliaryConsumer.close();
            } catch (Throwable var8) {
               var10.addSuppressed(var8);
            }

            throw var10;
         }

         kafkaAuxiliaryConsumer.close();
         return true;
      }

      kafkaAuxiliaryConsumer.close();
      return var7;
   }

   private void setOffsetsByTimestamp() {
      KafkaConsumer kafkaAuxiliaryConsumer = new KafkaConsumer(this.auxiliaryKafkaConsumerProperties);

      try {
         List partitionInfoList = kafkaAuxiliaryConsumer.partitionsFor(this.topic);
         if (partitionInfoList != null) {
            Map partitionsAndTimestampMap = (Map)partitionInfoList.stream().map((e) -> {
               return new TopicPartition(this.topic, e.partition());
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
                  }).collect(Collectors.toMap((entry) -> {
                     return (TopicPartition)entry.getKey();
                  }, (entry) -> {
                     return new OffsetAndMetadata(((OffsetAndTimestamp)entry.getValue()).offset());
                  }));
                  if (!offsetsToCommit.isEmpty()) {
                     kafkaAuxiliaryConsumer.commitSync(offsetsToCommit);
                  }
               }
            }
         }
      } catch (Throwable var7) {
         try {
            kafkaAuxiliaryConsumer.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      kafkaAuxiliaryConsumer.close();
   }
}
