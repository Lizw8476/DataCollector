package com.streamsets.pipeline.kafka.impl;

import com.codahale.metrics.Histogram;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.kafka.api.MessageAndOffset;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumer;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.lang.StringUtils;
import org.apache.kafka.clients.consumer.CommitFailedException;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.AuthorizationException;
import org.apache.kafka.common.errors.WakeupException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseKafkaConsumer09 implements SdcKafkaConsumer, ConsumerRebalanceListener {
   private static final int BLOCKING_QUEUE_SIZE = 10000;
   private static final int CONSUMER_POLLING_WINDOW_MS = 100;
   private static final String REBALANCE_IN_PROGRESS = "Rebalance In Progress";
   private static final String WAITING_ON_POLL = "Waiting on poll";
   public static final String KAFKA_CONFIG_BEAN_PREFIX = "kafkaConfigBean.";
   public static final String TIMESTAMPS = "timestamps.";
   public static final String KAFKA_AUTO_OFFSET_RESET = "kafkaAutoOffsetReset";
   protected Consumer kafkaConsumer;
   protected final String topic;
   private volatile long rebalanceTime;
   private ArrayBlockingQueue recordQueue;
   private final ScheduledExecutorService executorService;
   private KafkaConsumerRunner kafkaConsumerRunner;
   private final Map topicPartitionToOffsetMetadataMap;
   private final Object pollCommitMutex;
   private final AtomicBoolean rebalanceInProgress;
   private final AtomicBoolean needToCallPoll;
   private final Source.Context context;
   private final Histogram rebalanceHistogram;
   private final Map gaugeMap;
   private final Set currentAssignments = new HashSet();
   private boolean isInited = false;
   private static final Logger LOG = LoggerFactory.getLogger(BaseKafkaConsumer09.class);

   boolean isTimestampSupported() {
      return false;
   }

   boolean isTimestampEnabled() {
      return false;
   }

   MessageAndOffset getMessageAndOffset(ConsumerRecord message, boolean isEnabled) {
      return null;
   }

   public BaseKafkaConsumer09(String topic, Source.Context context, int batchSize) {
      this.topic = topic;
      this.topicPartitionToOffsetMetadataMap = new HashMap();
      this.recordQueue = new ArrayBlockingQueue(batchSize);
      this.executorService = new ScheduledThreadPoolExecutor(1);
      this.pollCommitMutex = new Object();
      this.rebalanceInProgress = new AtomicBoolean(false);
      this.needToCallPoll = new AtomicBoolean(false);
      this.context = context;
      this.rebalanceHistogram = context.createHistogram("Rebalance Time");
      this.gaugeMap = (Map)context.createGauge("Internal state").getValue();
   }

   public void validate(List issues, Stage.Context context) {
      if (this.isTimestampEnabled() && !this.isTimestampSupported()) {
         issues.add(context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.timestamps.", KafkaErrors.KAFKA_75, new Object[0]));
      }

      try {
         this.validateAutoOffsetReset(issues);
      } catch (StageException var5) {
         issues.add(context.createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaAutoOffsetReset", var5.getErrorCode(), new Object[0]));
      }

      if (issues.isEmpty()) {
         this.createConsumer();
         this.subscribeConsumer();

         try {
            this.kafkaConsumer.partitionsFor(this.topic);
         } catch (AuthorizationException | WakeupException var4) {
            this.handlePartitionsForException(issues, context, var4);
         }
      }

   }

   protected void subscribeConsumer() {
      this.kafkaConsumer.subscribe(Collections.singletonList(this.topic), this);
   }

   public void onPartitionsRevoked(Collection partitions) {
      this.rebalanceTime = System.currentTimeMillis();
      LOG.debug("Received onPartitionsRevoked call back for {}", StringUtils.join(partitions, ","));
      this.rebalanceInProgress.set(true);
      this.recordQueue.clear();
      if (!this.topicPartitionToOffsetMetadataMap.isEmpty()) {
         LOG.debug("Clearing offset map: {}", this.topicPartitionToOffsetMetadataMap.toString());
         this.topicPartitionToOffsetMetadataMap.clear();
      }

   }

   public void onPartitionsAssigned(Collection partitions) {
      LOG.debug("Received onPartitionsAssigned call back for {}", StringUtils.join(partitions, ","));
      this.rebalanceInProgress.set(false);
      this.rebalanceHistogram.update(System.currentTimeMillis() - this.rebalanceTime);
      this.currentAssignments.clear();
      this.currentAssignments.addAll(partitions);
   }

   public void init() throws StageException {
      Utils.checkState(!this.isInited, "SdcKafkaConsumer should not be initialized more than once");
      Utils.checkState(this.kafkaConsumer != null, "validate method must be called before init which creates the Kafka Consumer");
      this.kafkaConsumerRunner = new KafkaConsumerRunner(this, this.context);
      this.executorService.scheduleWithFixedDelay(this.kafkaConsumerRunner, 0L, 20L, TimeUnit.MILLISECONDS);
      this.isInited = true;
   }

   public Set getCurrentAssignments() {
      return Collections.unmodifiableSet(this.currentAssignments);
   }

   public void destroy() {
      if (this.kafkaConsumerRunner != null) {
         this.kafkaConsumerRunner.shutdown();
      }

      this.executorService.shutdownNow();
      if (this.kafkaConsumer != null) {
         try {
            synchronized(this.pollCommitMutex) {
               this.kafkaConsumer.close();
            }

            this.kafkaConsumer = null;
         } catch (Exception var4) {
            LOG.error("Error shutting down Kafka Consumer, reason: {}", var4.toString(), var4);
         }
      }

      this.isInited = false;
   }

   public void commit() {
      synchronized(this.pollCommitMutex) {
         if (this.rebalanceInProgress.get()) {
            LOG.debug("Kafka is rebalancing, not commiting offsets");
         } else if (this.needToCallPoll.get()) {
            LOG.debug("Waiting on poll to be properly called before continuing.");
         } else {
            try {
               if (this.topicPartitionToOffsetMetadataMap.isEmpty()) {
                  LOG.debug("Skipping committing offsets since we haven't consume anything.");
                  return;
               }

               LOG.debug("Committing offsets: {}", this.topicPartitionToOffsetMetadataMap.toString());
               this.kafkaConsumer.commitSync(this.topicPartitionToOffsetMetadataMap);
            } catch (CommitFailedException var8) {
               LOG.warn("Can't commit offset to Kafka: {}", var8.toString(), var8);
               this.needToCallPoll.set(true);
               this.recordQueue.clear();
            } finally {
               this.topicPartitionToOffsetMetadataMap.clear();
            }

         }
      }
   }

   public MessageAndOffset read() throws StageException {
      this.gaugeMap.put("Rebalance In Progress", this.rebalanceInProgress.get());
      this.gaugeMap.put("Waiting on poll", this.needToCallPoll.get());
      if (!this.rebalanceInProgress.get() && !this.needToCallPoll.get()) {
         ConsumerRecord next;
         try {
            next = (ConsumerRecord)this.recordQueue.poll(500L, TimeUnit.MILLISECONDS);
         } catch (InterruptedException var3) {
            Thread.currentThread().interrupt();
            throw this.createReadException(var3);
         }

         MessageAndOffset messageAndOffset = null;
         if (next != null) {
            this.updateEntry(next);
            messageAndOffset = this.getMessageAndOffset(next, this.isTimestampEnabled());
         }

         return messageAndOffset;
      } else {
         try {
            Thread.sleep(500L);
         } catch (InterruptedException var4) {
            Thread.currentThread().interrupt();
         }

         LOG.debug("Generating empty batch since the consumer is not ready to consume (rebalance={}, needToPoll={})", this.rebalanceInProgress.get(), this.needToCallPoll.get());
         return null;
      }
   }

   protected abstract void configureKafkaProperties(Properties var1);

   protected abstract void validateAutoOffsetReset(List var1) throws StageException;

   protected abstract void handlePartitionsForException(List var1, Stage.Context var2, KafkaException var3);

   protected abstract StageException createReadException(Exception var1);

   public String getVersion() {
      return "0.9";
   }

   private void updateEntry(ConsumerRecord next) {
      TopicPartition topicPartition = new TopicPartition(this.topic, next.partition());
      OffsetAndMetadata offsetAndMetadata = new OffsetAndMetadata(next.offset() + 1L);
      this.topicPartitionToOffsetMetadataMap.put(topicPartition, offsetAndMetadata);
   }

   protected void createConsumer() {
      Properties kafkaConsumerProperties = new Properties();
      this.configureKafkaProperties(kafkaConsumerProperties);
      LOG.debug("Creating Kafka Consumer with properties {}", kafkaConsumerProperties.toString());
      this.kafkaConsumer = new KafkaConsumer(kafkaConsumerProperties);
   }

   public Map getTopicPartitionToOffsetMetadataMap() {
      return Collections.unmodifiableMap(this.topicPartitionToOffsetMetadataMap);
   }

   static class KafkaConsumerRunner implements Runnable {
      private final AtomicBoolean closed = new AtomicBoolean(false);
      private final BaseKafkaConsumer09 consumer;
      private final Source.Context context;
      private boolean isErrorReported;
      private int countOfErrorRecords;

      public KafkaConsumerRunner(BaseKafkaConsumer09 consumer, Source.Context context) {
         this.consumer = consumer;
         this.context = context;
         this.isErrorReported = false;
         this.countOfErrorRecords = 0;
      }

      public void run() {
         try {
            ConsumerRecords poll;
            synchronized(this.consumer.pollCommitMutex) {
               BaseKafkaConsumer09.LOG.debug(String.format("Polling with current assignments: %s", StringUtils.join(this.consumer.currentAssignments, ",")));
               poll = this.consumer.kafkaConsumer.poll(100L);
               this.consumer.needToCallPoll.set(false);
            }

            BaseKafkaConsumer09.LOG.trace("Read {} messages from Kafka; current blockingQueue size: {}", poll.count(), this.consumer.recordQueue.size());
            Iterator var2 = poll.iterator();

            while(var2.hasNext()) {
               ConsumerRecord r = (ConsumerRecord)var2.next();
               if (this.consumer.needToCallPoll.get()) {
                  BaseKafkaConsumer09.LOG.info("Discarding cached and uncommitted messages retrieved from Kafka due to need to call poll().");
                  this.consumer.recordQueue.clear();
                  return;
               }

               if (!this.putConsumerRecord(r)) {
                  return;
               }
            }
         } catch (WakeupException var5) {
            if (!this.closed.get()) {
               throw var5;
            }
         } catch (Exception var6) {
            if (!this.isErrorReported || this.countOfErrorRecords > 1000) {
               this.isErrorReported = true;
               this.countOfErrorRecords = 0;
               BaseKafkaConsumer09.LOG.error(String.format("%s catch trying to serialize Kafka Record: %s", var6.getClass().toString(), var6.getLocalizedMessage()));
               this.context.reportError(var6);
            }

            ++this.countOfErrorRecords;
         }

      }

      public void shutdown() {
         this.closed.set(true);
         this.consumer.kafkaConsumer.wakeup();
      }

      private boolean putConsumerRecord(ConsumerRecord record) {
         try {
            this.consumer.recordQueue.put(record);
            this.isErrorReported = false;
            this.countOfErrorRecords = 0;
            return true;
         } catch (InterruptedException var3) {
            BaseKafkaConsumer09.LOG.error("Failed to poll KafkaConsumer, reason : {}", var3.toString(), var3);
            Thread.currentThread().interrupt();
            return false;
         }
      }
   }
}
