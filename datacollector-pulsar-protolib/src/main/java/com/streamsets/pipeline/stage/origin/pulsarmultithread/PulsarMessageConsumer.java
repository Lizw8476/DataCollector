package com.streamsets.pipeline.stage.origin.pulsarmultithread;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarSubscriptionType;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.apache.pulsar.client.api.BatchReceivePolicy;
import org.apache.pulsar.client.api.Consumer;
import org.apache.pulsar.client.api.ConsumerBuilder;
import org.apache.pulsar.client.api.Message;
import org.apache.pulsar.client.api.Messages;
import org.apache.pulsar.client.api.PulsarClient;
import org.apache.pulsar.client.api.PulsarClientException;
import org.apache.pulsar.client.api.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PulsarMessageConsumer implements AutoCloseable {
   private static final Logger LOG = LoggerFactory.getLogger(PulsarMessageConsumer.class);
   private PulsarSourceMultiThreadConfig pulsarConfig;
   private int batchSize;
   private int timeoutMs;
   private Consumer messageConsumer;
   private String consumerNameSuffix;

   public PulsarMessageConsumer(PulsarSourceMultiThreadConfig pulsarSourceMultiThreadConfig, int batchSize, int timeoutMs) throws StageException {
      this.initializeWrapper(pulsarSourceMultiThreadConfig, batchSize, timeoutMs, "");
   }

   public PulsarMessageConsumer(PulsarSourceMultiThreadConfig pulsarSourceMultiThreadConfig, int batchSize, int timeoutMs, String consumerNameSuffix) {
      this.initializeWrapper(pulsarSourceMultiThreadConfig, batchSize, timeoutMs, consumerNameSuffix);
   }

   private void initializeWrapper(PulsarSourceMultiThreadConfig pulsarSourceMultiThreadConfig, int batchSize, int timeoutMs, String consumerNameSuffix) {
      this.consumerNameSuffix = consumerNameSuffix;
      this.pulsarConfig = pulsarSourceMultiThreadConfig;
      this.batchSize = batchSize;
      this.timeoutMs = timeoutMs;
      this.initMessageConsumer(this.getPulsarConsumerBuilder());
   }

   private ConsumerBuilder getPulsarConsumerBuilder() {
      PulsarClient pulsarClient = this.pulsarConfig.getClient();
      Schema pulsarSchema = this.pulsarConfig.pulsarSchemaRegistryConfig.getPulsarSchema();
      ConsumerBuilder consumerBuilder = pulsarClient.newConsumer(pulsarSchema).subscriptionName(this.pulsarConfig.subscriptionName).consumerName(this.pulsarConfig.consumerName + this.consumerNameSuffix).receiverQueueSize(this.pulsarConfig.receiverQueueSize).subscriptionType(this.pulsarConfig.subscriptionType.getSubscriptionType()).subscriptionInitialPosition(this.pulsarConfig.subscriptionInitialPosition.getSubscriptionInitialPosition()).priorityLevel(this.pulsarConfig.priorityLevel);
      boolean haveProperties = this.pulsarConfig.properties != null && !this.pulsarConfig.properties.isEmpty();
      boolean notSharedConsumer = !this.pulsarConfig.subscriptionType.equals(PulsarSubscriptionType.SHARED);
      if (haveProperties) {
         consumerBuilder.properties(this.pulsarConfig.properties);
      }

      if (notSharedConsumer) {
         consumerBuilder = consumerBuilder.readCompacted(this.pulsarConfig.readCompacted);
      }

      consumerBuilder.batchReceivePolicy((new BatchReceivePolicy.Builder()).maxNumMessages(this.batchSize).timeout(this.timeoutMs, TimeUnit.MILLISECONDS).build());
      return consumerBuilder;
   }

   private void initMessageConsumer(ConsumerBuilder consumerBuilder) {
      switch (this.pulsarConfig.pulsarTopicsSelector) {
         case TOPICS_PATTERN:
            this.initMessageConsumerTopicsPattern(consumerBuilder);
            break;
         case TOPICS_LIST:
            this.initMessageConsumerTopicsList(consumerBuilder);
            break;
         case SINGLE_TOPIC:
            this.initMessageConsumerSingleTopic(consumerBuilder);
      }

      LOG.debug("Pulsar message consumer with name {} successfully created", this.pulsarConfig.consumerName);
   }

   private void initMessageConsumerTopicsPattern(ConsumerBuilder consumerBuilder) {
      try {
         this.messageConsumer = consumerBuilder.topicsPattern(Pattern.compile(this.pulsarConfig.topicsPattern)).patternAutoDiscoveryPeriod(this.pulsarConfig.patternAutoDiscoveryPeriod).subscribe();
      } catch (PulsarClientException var3) {
         throw new StageException(PulsarErrors.PULSAR_05, new Object[]{this.pulsarConfig.topicsPattern, this.pulsarConfig.subscriptionName, var3});
      }
   }

   private void initMessageConsumerTopicsList(ConsumerBuilder consumerBuilder) {
      try {
         this.messageConsumer = consumerBuilder.topics(this.pulsarConfig.topicsList).subscribe();
      } catch (PulsarClientException var3) {
         throw new StageException(PulsarErrors.PULSAR_06, new Object[]{this.pulsarConfig.subscriptionName, var3});
      }
   }

   private void initMessageConsumerSingleTopic(ConsumerBuilder consumerBuilder) {
      try {
         this.messageConsumer = consumerBuilder.topic(new String[]{this.pulsarConfig.originTopic}).subscribe();
      } catch (PulsarClientException var3) {
         throw new StageException(PulsarErrors.PULSAR_10, new Object[]{this.pulsarConfig.originTopic, this.pulsarConfig.subscriptionName, var3});
      }
   }

   public Messages pullMessages() throws PulsarClientException {
      return this.messageConsumer.batchReceive();
   }

   public void ackAllMessages(Messages messages) {
      Iterator var2 = messages.iterator();

      while(var2.hasNext()) {
         Message msg = (Message)var2.next();

         try {
            this.messageConsumer.acknowledge(msg.getMessageId());
         } catch (PulsarClientException var5) {
            throw new StageException(PulsarErrors.PULSAR_07, new Object[]{msg.getMessageId().toString(), var5.toString()});
         }
      }

   }

   public void ackCumulative(Message lastMessage) {
      try {
         this.messageConsumer.acknowledgeCumulative(lastMessage.getMessageId());
      } catch (PulsarClientException var3) {
         throw new StageException(PulsarErrors.PULSAR_07, new Object[]{lastMessage.getMessageId().toString(), var3.toString()});
      }
   }

   public void close() {
      try {
         if (this.messageConsumer != null) {
            this.messageConsumer.close();
            LOG.debug("Pulsar message consumer with name {} closed successfully", this.pulsarConfig.consumerName);
         }
      } catch (PulsarClientException var2) {
         LOG.warn("Could not close consumer with name {}", this.pulsarConfig.consumerName);
      }

   }
}
