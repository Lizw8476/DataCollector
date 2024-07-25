package com.streamsets.pipeline.lib.pulsar;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.lib.pulsar.config.PulsarGroups;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarMessageConsumer;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarSourceConfig;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarSubscriptionType;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarTopicsSelector;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.apache.pulsar.client.api.Consumer;
import org.apache.pulsar.client.api.ConsumerBuilder;
import org.apache.pulsar.client.api.Message;
import org.apache.pulsar.client.api.PulsarClient;
import org.apache.pulsar.client.api.PulsarClientException;
import org.apache.pulsar.client.api.Schema;
import org.apache.pulsar.client.api.SubscriptionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PulsarMessageConsumerImpl implements PulsarMessageConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(PulsarMessageConsumerImpl.class);
   private static final String PULSAR_SOURCE_CONFIG_TOPICS_PATTERN = "pulsarConfig.topicsPattern";
   private static final String PULSAR_SOURCE_CONFIG_TOPICS_LIST = "pulsarConfig.topicsList";
   private static final String PULSAR_SOURCE_CONFIG_DESTINATION_TOPIC = "pulsarConfig.originTopic";
   private static final int POLL_INTERVAL = 100;
   private final BasicConfig basicConfig;
   private final PulsarSourceConfig pulsarConfig;
   private final PulsarMessageConverter pulsarMessageConverter;
   private Consumer messageConsumer;
   private Message lastSentButNotACKMessage;
   private List sentButNotACKMessages;

   public PulsarMessageConsumerImpl(BasicConfig basicConfig, PulsarSourceConfig pulsarSourceConfig, PulsarMessageConverter pulsarMessageConverter) {
      this.basicConfig = basicConfig;
      this.pulsarConfig = pulsarSourceConfig;
      this.pulsarMessageConverter = pulsarMessageConverter;
   }

   public Message getLastSentButNotACKMessage() {
      return this.lastSentButNotACKMessage;
   }

   public List getSentButNotACKMessages() {
      return this.sentButNotACKMessages;
   }

   public List init(Source.Context context) {
      List issues = new ArrayList(this.pulsarConfig.init(context));
      if (issues.isEmpty()) {
         PulsarClient pulsarClient = this.pulsarConfig.getClient();
         Schema pulsarSchema = this.pulsarConfig.pulsarSchemaRegistryConfig.getPulsarSchema();
         ConsumerBuilder consumerBuilder = pulsarClient.newConsumer(pulsarSchema).subscriptionName(this.pulsarConfig.subscriptionName).consumerName(this.pulsarConfig.consumerName).receiverQueueSize(this.pulsarConfig.receiverQueueSize).subscriptionType(this.pulsarConfig.subscriptionType.getSubscriptionType()).subscriptionInitialPosition(this.pulsarConfig.subscriptionInitialPosition.getSubscriptionInitialPosition()).priorityLevel(this.pulsarConfig.priorityLevel);
         if (this.pulsarConfig.properties != null && !this.pulsarConfig.properties.isEmpty()) {
            consumerBuilder.properties(this.pulsarConfig.properties);
         }

         if (!this.pulsarConfig.subscriptionType.equals(PulsarSubscriptionType.SHARED)) {
            consumerBuilder = consumerBuilder.readCompacted(this.pulsarConfig.readCompacted);
         }

         issues.addAll(this.initMessageConsumer(context, consumerBuilder));
      }

      this.sentButNotACKMessages = new ArrayList();
      this.lastSentButNotACKMessage = null;
      return issues;
   }

   private List initMessageConsumer(Source.Context context, ConsumerBuilder consumerBuilder) {
      List issues = new ArrayList();
      if (this.pulsarConfig.pulsarTopicsSelector.equals(PulsarTopicsSelector.TOPICS_PATTERN)) {
         try {
            this.messageConsumer = consumerBuilder.topicsPattern(Pattern.compile(this.pulsarConfig.topicsPattern)).patternAutoDiscoveryPeriod(this.pulsarConfig.patternAutoDiscoveryPeriod).subscribe();
         } catch (PulsarClientException var7) {
            issues.add(context.createConfigIssue(PulsarGroups.PULSAR.name(), "pulsarConfig.topicsPattern", PulsarErrors.PULSAR_05, new Object[]{this.pulsarConfig.topicsPattern, this.pulsarConfig.subscriptionName, String.valueOf(var7)}));
            LOG.info(Utils.format(PulsarErrors.PULSAR_05.getMessage(), new Object[]{this.pulsarConfig.topicsPattern, this.pulsarConfig.subscriptionName, String.valueOf(var7)}), var7);
         }
      } else if (this.pulsarConfig.pulsarTopicsSelector.equals(PulsarTopicsSelector.TOPICS_LIST)) {
         try {
            this.messageConsumer = consumerBuilder.topics(this.pulsarConfig.topicsList).subscribe();
         } catch (PulsarClientException var6) {
            issues.add(context.createConfigIssue(PulsarGroups.PULSAR.name(), "pulsarConfig.topicsList", PulsarErrors.PULSAR_06, new Object[]{this.pulsarConfig.subscriptionName, String.valueOf(var6)}));
            LOG.info(Utils.format(PulsarErrors.PULSAR_06.getMessage(), new Object[]{this.pulsarConfig.subscriptionName, String.valueOf(var6)}), var6);
         }
      } else {
         try {
            this.messageConsumer = consumerBuilder.topic(new String[]{this.pulsarConfig.originTopic}).subscribe();
         } catch (PulsarClientException var5) {
            issues.add(context.createConfigIssue(PulsarGroups.PULSAR.name(), "pulsarConfig.originTopic", PulsarErrors.PULSAR_10, new Object[]{this.pulsarConfig.originTopic, this.pulsarConfig.subscriptionName, String.valueOf(var5)}));
            LOG.info(Utils.format(PulsarErrors.PULSAR_10.getMessage(), new Object[]{this.pulsarConfig.originTopic, this.pulsarConfig.subscriptionName, String.valueOf(var5)}), var5);
         }
      }

      return issues;
   }

   public int take(BatchMaker batchMaker, Source.Context context, int batchSize) {
      long startTime = System.currentTimeMillis();

      int numMessagesConsumed;
      for(numMessagesConsumed = 0; System.currentTimeMillis() - startTime < (long)this.basicConfig.maxWaitTime && numMessagesConsumed < batchSize; numMessagesConsumed += this.getAndProcessMessage(context, batchMaker, startTime)) {
         if (LOG.isTraceEnabled()) {
            LOG.trace("Attempting to take up to '{}' messages", batchSize - numMessagesConsumed);
         }
      }

      return numMessagesConsumed;
   }

   private int getAndProcessMessage(Source.Context context, BatchMaker batchMaker, long start) {
      int numMessagesConsumed = 0;

      try {
         Message message = this.getMessage(context, start);
         if (message != null) {
            if (LOG.isTraceEnabled()) {
               LOG.trace("Got message: '{}'", new String(message.getData()));
            }

            String messageId = Base64.getEncoder().encodeToString(message.getMessageId().toByteArray());
            numMessagesConsumed += this.pulsarMessageConverter.convert(batchMaker, context, messageId, message);
            boolean notSingleTopic = !this.pulsarConfig.pulsarTopicsSelector.equals(PulsarTopicsSelector.SINGLE_TOPIC);
            boolean notExclusiveSubscription = !SubscriptionType.Exclusive.equals(this.pulsarConfig.subscriptionType.getSubscriptionType());
            if (!notSingleTopic && !notExclusiveSubscription) {
               this.lastSentButNotACKMessage = message;
            } else {
               this.sentButNotACKMessages.add(message);
            }
         }

         return numMessagesConsumed;
      } catch (RuntimeException var10) {
         throw new StageException(PulsarErrors.PULSAR_08, new Object[]{var10.toString(), var10});
      }
   }

   public Message getMessage(Source.Context context, long start) {
      int pollInterval = (int)Math.max(0L, (long)this.basicConfig.maxWaitTime - (System.currentTimeMillis() - start));
      return (Message)context.remoteIdleCall(() -> {
         return this.messageConsumer.receive(pollInterval, TimeUnit.MILLISECONDS);
      }, (i) -> {
         return i == null;
      }, "Poll interval of at most {}ms waiting for messages.", new Object[]{pollInterval});
   }

   public void ack() {
      if (this.pulsarConfig.pulsarTopicsSelector.equals(PulsarTopicsSelector.SINGLE_TOPIC) && SubscriptionType.Exclusive.equals(this.pulsarConfig.subscriptionType.getSubscriptionType())) {
         if (this.lastSentButNotACKMessage != null) {
            try {
               this.messageConsumer.acknowledgeCumulative(this.lastSentButNotACKMessage.getMessageId());
               this.lastSentButNotACKMessage = null;
            } catch (PulsarClientException var4) {
               throw new StageException(PulsarErrors.PULSAR_07, new Object[]{new String(this.lastSentButNotACKMessage.getMessageId().toByteArray()), var4.toString(), var4});
            }
         }
      } else {
         Iterator var1 = this.sentButNotACKMessages.iterator();

         while(var1.hasNext()) {
            Message msg = (Message)var1.next();

            try {
               this.messageConsumer.acknowledge(msg.getMessageId());
            } catch (PulsarClientException var5) {
               throw new StageException(PulsarErrors.PULSAR_07, new Object[]{new String(msg.getMessageId().toByteArray()), var5.toString(), var5});
            }
         }

         this.sentButNotACKMessages.clear();
      }

   }

   public void close() {
      try {
         if (this.messageConsumer != null) {
            this.messageConsumer.close();
         }
      } catch (PulsarClientException var2) {
         LOG.warn("Could not close consumer subscription {} for topic {}: ", new Object[]{this.messageConsumer.getSubscription(), this.messageConsumer.getTopic(), var2});
      }

      this.pulsarConfig.destroy();
   }
}
