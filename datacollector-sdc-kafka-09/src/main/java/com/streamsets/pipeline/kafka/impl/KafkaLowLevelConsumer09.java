package com.streamsets.pipeline.kafka.impl;

import com.google.common.net.HostAndPort;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumer;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import kafka.api.FetchRequest;
import kafka.api.FetchRequestBuilder;
import kafka.api.OffsetRequest;
import kafka.api.PartitionOffsetRequestInfo;
import kafka.cluster.BrokerEndPoint;
import kafka.common.ErrorMapping;
import kafka.common.TopicAndPartition;
import kafka.javaapi.FetchResponse;
import kafka.javaapi.OffsetResponse;
import kafka.javaapi.PartitionMetadata;
import kafka.javaapi.TopicMetadata;
import kafka.javaapi.TopicMetadataRequest;
import kafka.javaapi.TopicMetadataResponse;
import kafka.javaapi.consumer.SimpleConsumer;
import kafka.message.MessageAndOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaLowLevelConsumer09 implements SdcKafkaLowLevelConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaLowLevelConsumer09.class);
   private static final int METADATA_READER_TIME_OUT = 10000;
   private static final int BUFFER_SIZE = 65536;
   private static final long ONE_SECOND = 1000L;
   private static final String METADATA_READER_CLIENT = "metadataReaderClient";
   private final String topic;
   private final int partition;
   private final HostAndPort broker;
   private final String clientName;
   private final int minFetchSize;
   private final int maxFetchSize;
   private final int maxWaitTime;
   private List replicaBrokers;
   private SimpleConsumer consumer;
   private HostAndPort leader;

   public KafkaLowLevelConsumer09(String topic, int partition, HostAndPort broker, int minFetchSize, int maxFetchSize, int maxWaitTime, String clientName) {
      this.topic = topic;
      this.partition = partition;
      this.broker = broker;
      this.maxFetchSize = maxFetchSize;
      this.minFetchSize = minFetchSize;
      this.maxWaitTime = maxWaitTime;
      this.clientName = clientName;
      this.replicaBrokers = new ArrayList();
   }

   public void init() throws StageException {
      List brokers = new ArrayList();
      brokers.add(this.broker);
      PartitionMetadata metadata = this.getPartitionMetadata(brokers, this.topic, this.partition);
      if (metadata == null) {
         LOG.error(KafkaErrors.KAFKA_23.getMessage(), this.topic, this.partition);
         throw new StageException(KafkaErrors.KAFKA_23, new Object[]{this.topic, this.partition});
      } else if (metadata.leader() == null) {
         LOG.error(KafkaErrors.KAFKA_24.getMessage(), this.topic, this.partition);
         throw new StageException(KafkaErrors.KAFKA_24, new Object[]{this.topic, this.partition});
      } else {
         this.leader = HostAndPort.fromParts(metadata.leader().host(), metadata.leader().port());
         LOG.info("Creating SimpleConsumer using the following configuration: host {}, port {}, max wait time {}, max fetch size {}, client columnName {}", new Object[]{this.leader.getHostText(), this.leader.getPort(), this.maxWaitTime, this.maxFetchSize, this.clientName});
         this.consumer = new SimpleConsumer(this.leader.getHostText(), this.leader.getPort(), this.maxWaitTime, this.maxFetchSize, this.clientName);
      }
   }

   public void destroy() {
      if (this.consumer != null) {
         this.consumer.close();
      }

   }

   public String getVersion() {
      return "0.9";
   }

   public List read(long offset) throws StageException {
      FetchRequest req = this.buildFetchRequest(offset);

      FetchResponse fetchResponse;
      try {
         fetchResponse = this.consumer.fetch(req);
      } catch (Exception var14) {
         if (var14 instanceof SocketTimeoutException) {
            LOG.warn(KafkaErrors.KAFKA_28.getMessage());
            return Collections.emptyList();
         }

         throw new StageException(KafkaErrors.KAFKA_29, new Object[]{var14.toString(), var14});
      }

      if (fetchResponse.hasError()) {
         short code = fetchResponse.errorCode(this.topic, this.partition);
         if (code == ErrorMapping.OffsetOutOfRangeCode()) {
            offset = this.getLastOffset(this.consumer, this.topic, this.partition, OffsetRequest.LatestTime(), this.clientName);
         } else {
            this.consumer.close();
            this.consumer = null;
            this.leader = this.findNewLeader(this.leader, this.topic, this.partition);
         }

         req = this.buildFetchRequest(offset);
         fetchResponse = this.consumer.fetch(req);
         if (fetchResponse.hasError()) {
            LOG.error(KafkaErrors.KAFKA_26.getMessage(), new Object[]{this.topic, this.partition, offset});
         }
      }

      List partitionToPayloadMapArrayList = new ArrayList();
      Iterator var6 = fetchResponse.messageSet(this.topic, this.partition).iterator();

      while(var6.hasNext()) {
         MessageAndOffset messageAndOffset = (MessageAndOffset)var6.next();
         long currentOffset = messageAndOffset.offset();
         if (currentOffset < offset) {
            LOG.warn(KafkaErrors.KAFKA_27.getMessage(), currentOffset, offset);
         } else {
            ByteBuffer payload = messageAndOffset.message().payload();
            Object key = messageAndOffset.message().key();
            byte[] bytes = new byte[payload.limit()];
            payload.get(bytes);
            com.streamsets.pipeline.kafka.api.MessageAndOffset partitionToPayloadMap = new com.streamsets.pipeline.kafka.api.MessageAndOffset(key, bytes, messageAndOffset.nextOffset(), this.partition);
            partitionToPayloadMapArrayList.add(partitionToPayloadMap);
         }
      }

      return partitionToPayloadMapArrayList;
   }

   private long getLastOffset(SimpleConsumer consumer, String topic, int partition, long whichTime, String clientName) throws StageException {
      try {
         TopicAndPartition topicAndPartition = new TopicAndPartition(topic, partition);
         Map requestInfo = new HashMap();
         requestInfo.put(topicAndPartition, new PartitionOffsetRequestInfo(whichTime, 1));
         kafka.javaapi.OffsetRequest request = new kafka.javaapi.OffsetRequest(requestInfo, OffsetRequest.CurrentVersion(), clientName);
         OffsetResponse response = consumer.getOffsetsBefore(request);
         if (response.hasError()) {
            LOG.error(KafkaErrors.KAFKA_22.getMessage(), consumer.host() + ":" + consumer.port(), response.errorCode(topic, partition));
            return 0L;
         } else {
            long[] offsets = response.offsets(topic, partition);
            return offsets[0];
         }
      } catch (Exception var12) {
         LOG.error(KafkaErrors.KAFKA_30.getMessage(), var12.toString(), var12);
         throw new StageException(KafkaErrors.KAFKA_30, new Object[]{var12.toString(), var12});
      }
   }

   private HostAndPort findNewLeader(HostAndPort oldLeader, String topic, int partition) throws StageException {
      for(int i = 0; i < 3; ++i) {
         PartitionMetadata metadata = this.getPartitionMetadata(this.replicaBrokers, topic, partition);
         boolean sleep;
         if (metadata != null && metadata.leader() != null) {
            if (!oldLeader.getHostText().equalsIgnoreCase(metadata.leader().host()) || i != 0) {
               return HostAndPort.fromParts(metadata.leader().host(), metadata.leader().port());
            }

            sleep = true;
         } else {
            sleep = true;
         }

         if (sleep) {
            ThreadUtil.sleep(1000L);
         }
      }

      LOG.error(KafkaErrors.KAFKA_21.getMessage());
      throw new StageException(KafkaErrors.KAFKA_21, new Object[0]);
   }

   private PartitionMetadata getPartitionMetadata(List brokers, String topic, int partition) {
      PartitionMetadata returnMetaData = null;
      Iterator var5 = brokers.iterator();

      label126:
      while(var5.hasNext()) {
         HostAndPort broker = (HostAndPort)var5.next();
         SimpleConsumer simpleConsumer = null;

         try {
            LOG.info("Creating SimpleConsumer using the following configuration: host {}, port {}, max wait time {}, max fetch size {}, client columnName {}", new Object[]{broker.getHostText(), broker.getPort(), 10000, 65536, "metadataReaderClient"});
            simpleConsumer = new SimpleConsumer(broker.getHostText(), broker.getPort(), 10000, 65536, "metadataReaderClient");
            List topics = Collections.singletonList(topic);
            TopicMetadataRequest req = new TopicMetadataRequest(topics);
            TopicMetadataResponse resp = simpleConsumer.send(req);
            List metaData = resp.topicsMetadata();
            Iterator var12 = metaData.iterator();

            while(true) {
               while(true) {
                  if (!var12.hasNext()) {
                     continue label126;
                  }

                  TopicMetadata item = (TopicMetadata)var12.next();
                  Iterator var14 = item.partitionsMetadata().iterator();

                  while(var14.hasNext()) {
                     PartitionMetadata part = (PartitionMetadata)var14.next();
                     if (part.partitionId() == partition) {
                        returnMetaData = part;
                        break;
                     }
                  }
               }
            }
         } catch (Exception var19) {
            LOG.error(KafkaErrors.KAFKA_25.getMessage(), new Object[]{broker.toString(), topic, partition, var19.toString(), var19});
         } finally {
            if (simpleConsumer != null) {
               simpleConsumer.close();
            }

         }
      }

      if (returnMetaData != null) {
         this.replicaBrokers.clear();
         var5 = returnMetaData.replicas().iterator();

         while(var5.hasNext()) {
            BrokerEndPoint replica = (BrokerEndPoint)var5.next();
            this.replicaBrokers.add(HostAndPort.fromParts(replica.host(), replica.port()));
         }
      }

      return returnMetaData;
   }

   public long getOffsetToRead(boolean fromBeginning) throws StageException {
      long whichTime = OffsetRequest.LatestTime();
      if (fromBeginning) {
         whichTime = OffsetRequest.EarliestTime();
      }

      return this.getLastOffset(this.consumer, this.topic, this.partition, whichTime, this.clientName);
   }

   private FetchRequest buildFetchRequest(long offset) {
      LOG.info("Building fetch request with clientId {}, minBytes {}, maxWait {}, topic {}, partition {}, offset {}, max fetch size {}.", new Object[]{this.clientName, this.minFetchSize, this.maxWaitTime, this.topic, this.partition, offset, this.maxFetchSize});
      return (new FetchRequestBuilder()).clientId(this.clientName).minBytes(this.minFetchSize).maxWait(this.maxWaitTime).addFetch(this.topic, this.partition, offset, this.maxFetchSize).build();
   }
}
