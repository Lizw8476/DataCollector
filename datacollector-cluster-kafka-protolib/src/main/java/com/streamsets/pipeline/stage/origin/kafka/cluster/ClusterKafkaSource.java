package com.streamsets.pipeline.stage.origin.kafka.cluster;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.cluster.Consumer;
import com.streamsets.pipeline.cluster.ControlChannel;
import com.streamsets.pipeline.cluster.DataChannel;
import com.streamsets.pipeline.cluster.Producer;
import com.streamsets.pipeline.impl.OffsetAndResult;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.stage.origin.kafka.BaseKafkaSource;
import com.streamsets.pipeline.stage.origin.kafka.KafkaConfigBean;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClusterKafkaSource extends BaseKafkaSource implements OffsetCommitter, ClusterSource, ErrorListener {
   private static final Logger LOG = LoggerFactory.getLogger(ClusterKafkaSource.class);
   private static final String NO_OF_PARTITIONS = "partitionCount";
   private static final String AUTO_OFFSET_RESET = "auto.offset.reset";
   private final ControlChannel controlChannel = new ControlChannel();
   private final DataChannel dataChannel = new DataChannel();
   private final Producer producer;
   private final Consumer consumer;
   private long recordsProduced;

   public ClusterKafkaSource(KafkaConfigBean conf) {
      super(conf);
      this.producer = new Producer(this.controlChannel, this.dataChannel);
      this.consumer = new Consumer(this.controlChannel, this.dataChannel);
      this.recordsProduced = 0L;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      OffsetAndResult offsetAndResult = this.consumer.take();
      long offset = (Long)offsetAndResult.getOffset();
      String messageId = String.format("kafka::%s::unknown", offset);
      Iterator var8 = offsetAndResult.getResult().iterator();

      while(var8.hasNext()) {
         Map.Entry messageAndPartition = (Map.Entry)var8.next();
         messageId = String.format("kafka::%s::%d", this.conf.topic, offset);
         List records = this.processKafkaMessageDefault(messageAndPartition.getKey(), new String((byte[])messageAndPartition.getKey()), offset, messageId, (byte[])messageAndPartition.getValue());
         ++offset;
         Iterator var11 = records.iterator();

         while(var11.hasNext()) {
            Record record = (Record)var11.next();
            batchMaker.addRecord(record, new String[0]);
         }
      }

      return messageId;
   }

   public long getRecordsProduced() {
      return this.recordsProduced;
   }

   protected List init() {
      List errors = super.init();
      if (errors.isEmpty()) {
         LOG.info("Successfully initialized Spark Kafka Consumer");
      }

      return errors;
   }

   public void destroy() {
      this.shutdown();
      if (this.kafkaConsumer != null) {
         this.kafkaConsumer.destroy();
      }

      super.destroy();
   }

   public void commit(String offset) throws StageException {
      this.consumer.commit(offset);
   }

   public Object put(List batch) throws InterruptedException {
      Object expectedOffset = this.producer.put(new OffsetAndResult(this.recordsProduced, batch));
      this.recordsProduced += (long)batch.size();
      return expectedOffset;
   }

   public void completeBatch() throws InterruptedException {
      this.producer.waitForCommit();
   }

   public void errorNotification(Throwable throwable) {
      this.consumer.error(throwable);
   }

   public boolean inErrorState() {
      return this.producer.inErrorState() || this.consumer.inErrorState();
   }

   public String getName() {
      return "kafka";
   }

   public boolean isInBatchMode() {
      return false;
   }

   public Map getConfigsToShip() {
      try {
         Map configBeanPrefixedMap = new HashMap();
         this.conf.kafkaConsumerConfigs.forEach((k, v) -> {
            configBeanPrefixedMap.put("EXTRA_KAFKA_CONFIG_PREFIX_" + k.trim(), v);
         });
         if (this.conf.connectionConfig.connection.metadataBrokerList != null) {
            configBeanPrefixedMap.put("kafkaConfigBean.metadataBrokerList", this.conf.connectionConfig.connection.metadataBrokerList);
         }

         if (this.conf.zookeeperConnect != null) {
            configBeanPrefixedMap.put("kafkaConfigBean.zookeeperConnect", this.conf.zookeeperConnect);
         }

         configBeanPrefixedMap.put("kafkaConfigBean.topic", this.conf.topic);
         configBeanPrefixedMap.put("kafkaConfigBean.consumerGroup", this.conf.consumerGroup);
         configBeanPrefixedMap.put("kafkaConfigBean.auto.offset.reset", this.conf.kafkaAutoOffsetReset.name().toLowerCase());
         return (new ImmutableMap.Builder()).put("partitionCount", String.valueOf(this.getParallelism())).putAll(configBeanPrefixedMap).build();
      } catch (StageException var2) {
         throw new RuntimeException(var2);
      }
   }

   public void shutdown() {
      this.producer.complete();
   }

   public void postDestroy() {
   }

   protected void validateAdditionalProperties(Map additionalProperties, List issues) {
      Set forbiddenProperties = new HashSet(Arrays.asList("metadataBrokerList", "zookeeperConnect", "topic", "consumerGroup"));
      forbiddenProperties.retainAll(additionalProperties.keySet());
      if (!this.conf.overrideConfigurations && !forbiddenProperties.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaConsumerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
