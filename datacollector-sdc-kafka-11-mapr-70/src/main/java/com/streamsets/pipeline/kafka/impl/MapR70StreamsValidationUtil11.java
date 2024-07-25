package com.streamsets.pipeline.kafka.impl;

import com.mapr.db.exceptions.TableNotFoundException;
import com.mapr.streams.Admin;
import com.mapr.streams.Streams;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import com.streamsets.pipeline.lib.kafka.BaseKafkaValidationUtil;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.maprstreams.MapRStreamsErrors;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.apache.hadoop.conf.Configuration;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapR70StreamsValidationUtil11 extends BaseKafkaValidationUtil implements SdcKafkaValidationUtil {
   private static final Logger LOG = LoggerFactory.getLogger(MapR70StreamsValidationUtil11.class);
   private final Set streamCache = new HashSet();
   private static final String KAFKA_VERSION = "0.11";
   public static final String KAFKA_CONFIG_BEAN_PREFIX = "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.";
   public static final String STREAMS_RPC_TIMEOUT_MS = "streams.rpc.timeout.ms";
   public static final String ORG_APACHE_KAFKA_COMMON_SERIALIZATION_STRING_SERIALIZER = "org.apache.kafka.common.serialization.StringSerializer";
   public static final String ORG_APACHE_KAFKA_COMMON_SERIALIZATION_STRING_DESERIALIZER = "org.apache.kafka.common.serialization.StringDeserializer";
   private final boolean overrideConfigurations;

   MapR70StreamsValidationUtil11(boolean overrideConfigurations) {
      this.overrideConfigurations = overrideConfigurations;
   }

   public String getVersion() {
      return "0.11";
   }

   public List validateKafkaBrokerConnectionString(List issues, String connectionString, String configGroupName, String configName, Stage.Context context) {
      List kafkaBrokers = new ArrayList();
      return kafkaBrokers;
   }

   public List validateZkConnectionString(List issues, String connectString, String configGroupName, String configName, Stage.Context context) {
      List kafkaBrokers = new ArrayList();
      return kafkaBrokers;
   }

   public int getPartitionCount(String metadataBrokerList, String topic, Map kafkaClientConfigs, int messageSendMaxRetries, long retryBackoffMs) throws StageException {
      int partitionCount = -1;

      try {
         Consumer kafkaConsumer = this.createTopicMetadataClient();

         try {
            List partitionInfoList = kafkaConsumer.partitionsFor(topic);
            if (partitionInfoList != null) {
               partitionCount = partitionInfoList.size();
            }
         } catch (Throwable var12) {
            if (kafkaConsumer != null) {
               try {
                  kafkaConsumer.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (kafkaConsumer != null) {
            kafkaConsumer.close();
         }

         return partitionCount;
      } catch (KafkaException var13) {
         LOG.error(KafkaErrors.KAFKA_41.getMessage(), new Object[]{topic, var13.toString(), var13});
         throw new StageException(KafkaErrors.KAFKA_41, new Object[]{topic, var13.toString(), var13});
      }
   }

   public boolean validateTopicExistence(Stage.Context context, String groupName, String configName, List kafkaBrokers, String metadataBrokerList, String topic, Map kafkaClientConfigs, List issues, boolean producer) {
      boolean valid = true;
      if (topic != null && !topic.isEmpty()) {
         try {
            Consumer kafkaConsumer = this.createTopicMetadataClient();

            try {
               List partitionInfos = kafkaConsumer.partitionsFor(topic);
               if (null == partitionInfos || partitionInfos.isEmpty()) {
                  issues.add(context.createConfigIssue(groupName, "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.topic", MapRStreamsErrors.MAPRSTREAMS_02, new Object[]{topic}));
                  valid = false;
               }
            } catch (Throwable var16) {
               if (kafkaConsumer != null) {
                  try {
                     kafkaConsumer.close();
                  } catch (Throwable var15) {
                     var16.addSuppressed(var15);
                  }
               }

               throw var16;
            }

            if (kafkaConsumer != null) {
               kafkaConsumer.close();
            }
         } catch (KafkaException var17) {
            LOG.error(MapRStreamsErrors.MAPRSTREAMS_01.getMessage(), new Object[]{topic, var17.toString(), var17});
            issues.add(context.createConfigIssue(groupName, configName, MapRStreamsErrors.MAPRSTREAMS_01, new Object[]{topic, var17.getMessage()}));
            valid = false;
         }
      } else {
         issues.add(context.createConfigIssue(groupName, configName, KafkaErrors.KAFKA_05, new Object[0]));
         valid = false;
      }

      return valid;
   }

   public void createTopicIfNotExists(String topic, Map kafkaClientConfigs, String metadataBrokerList) throws StageException {
      if (topic.startsWith("/") && topic.contains(":")) {
         String[] path = topic.split(":");
         if (path.length != 2) {
            throw new StageException(MapRStreamsErrors.MAPRSTREAMS_21, new Object[]{topic});
         }

         String streamPath = path[0];
         if (!this.streamCache.contains(streamPath)) {
            Configuration conf = new Configuration();
            kafkaClientConfigs.forEach((k, v) -> {
               conf.set(k, v.toString());
            });
            Admin streamAdmin = null;

            try {
               streamAdmin = Streams.newAdmin(conf);
               streamAdmin.countTopics(streamPath);
               this.streamCache.add(streamPath);
            } catch (TableNotFoundException var16) {
               LOG.debug("Stream not found. Creating a new stream: " + streamPath);

               try {
                  streamAdmin.createStream(streamPath, Streams.newStreamDescriptor());
                  this.streamCache.add(streamPath);
               } catch (IOException var15) {
                  throw new StageException(MapRStreamsErrors.MAPRSTREAMS_22, new Object[]{streamPath, var16.getMessage(), var16});
               }
            } catch (IllegalArgumentException | IOException var17) {
               throw new StageException(MapRStreamsErrors.MAPRSTREAMS_23, new Object[]{var17.getMessage(), var17});
            } finally {
               if (streamAdmin != null) {
                  streamAdmin.close();
               }

            }
         }
      }

      Producer kafkaProducer = this.createProducerTopicMetadataClient(kafkaClientConfigs);
      kafkaProducer.partitionsFor(topic);
      kafkaProducer.close();
   }

   protected Consumer createTopicMetadataClient() {
      Properties props = new Properties();
      props.put("group.id", "sdcTopicMetadataClient");
      props.put("enable.auto.commit", "false");
      props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
      props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
      return new KafkaConsumer(props);
   }

   protected Producer createProducerTopicMetadataClient(Map kafkaClientConfigs) {
      Properties props = new Properties();
      props.put("client.id", "topicMetadataClient");
      props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
      props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
      if (kafkaClientConfigs == null || !kafkaClientConfigs.containsKey("streams.rpc.timeout.ms")) {
         props.put("streams.rpc.timeout.ms", 60000);
      }

      this.addUserConfiguredProperties(kafkaClientConfigs, props);
      return new KafkaProducer(props);
   }

   private void addUserConfiguredProperties(Map kafkaClientConfigs, Properties props) {
      if (kafkaClientConfigs != null && !kafkaClientConfigs.isEmpty()) {
         if (!this.overrideConfigurations) {
            kafkaClientConfigs.remove("key.serializer");
            kafkaClientConfigs.remove("value.serializer");
         }

         Iterator var3 = kafkaClientConfigs.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry producerConfig = (Map.Entry)var3.next();
            props.put(producerConfig.getKey(), producerConfig.getValue());
         }
      }

   }
}
