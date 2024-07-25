package com.streamsets.pipeline.stage.origin.pulsarmultithread;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarTopicsSelector;
import com.streamsets.pipeline.support.service.ServicesUtil;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.apache.pulsar.client.api.Message;
import org.apache.pulsar.client.api.Messages;
import org.apache.pulsar.client.api.PulsarClientException;
import org.apache.pulsar.client.api.SubscriptionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PulsarConsumerRunnable implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(PulsarConsumerRunnable.class);
   public static final String PULSAR_TOPIC_HEADER = "pulsar.topic";
   private final int taskId;
   private final int batchSize;
   private final BasicConfig basicConfig;
   private final MessageConfig messageConfig;
   private final PulsarSourceMultiThreadConfig pulsarConfig;
   private final PushSource.Context context;
   private final boolean mustAckAllMessages;
   private final PulsarMessageConsumer sharedPulsarMessageConsumer;

   PulsarConsumerRunnable(int taskId, int batchSize, PulsarSourceMultiThreadConfig pulsarConfig, BasicConfig basicConfig, MessageConfig messageConfig, PushSource.Context context, PulsarMessageConsumer sharedPulsarMessageConsumer) {
      this.taskId = taskId;
      this.batchSize = batchSize;
      this.pulsarConfig = pulsarConfig;
      this.basicConfig = basicConfig;
      this.messageConfig = messageConfig;
      this.context = context;
      this.sharedPulsarMessageConsumer = sharedPulsarMessageConsumer;
      boolean isSingleTopic = pulsarConfig.pulsarTopicsSelector.equals(PulsarTopicsSelector.SINGLE_TOPIC);
      boolean isExclusive = pulsarConfig.subscriptionType.getSubscriptionType().equals(SubscriptionType.Exclusive);
      this.mustAckAllMessages = !isSingleTopic || !isExclusive || pulsarConfig.numberOfThreads > 1;
   }

   public Void call() {
      Thread.currentThread().setName("PulsarThreadTask-" + this.taskId);
      LOG.debug("Pulsar Task #{} starts processing in thread {}", this.taskId, Thread.currentThread().getId());
      if (this.sharedPulsarMessageConsumer != null) {
         LOG.debug("Using the shared pulsarMessageConsumer");
         this.produce(this.sharedPulsarMessageConsumer);
      } else {
         LOG.debug("Creating a new pulsarMessageConsumer");
         this.startConsumerAndProduce(this.taskId, this.batchSize);
      }

      LOG.debug("Pulsar Task #{} stops processing in thread {}", this.taskId, Thread.currentThread().getId());
      return null;
   }

   private void startConsumerAndProduce(int taskId, int batchSize) {
      String consumerNameSuffix = this.pulsarConfig.numberOfThreads > 1 ? "-" + taskId : "";
      PulsarMessageConsumer messageConsumer = new PulsarMessageConsumer(this.pulsarConfig, batchSize, this.basicConfig.maxWaitTime, consumerNameSuffix);

      try {
         this.produce(messageConsumer);
      } catch (Throwable var8) {
         try {
            messageConsumer.close();
         } catch (Throwable var7) {
            var8.addSuppressed(var7);
         }

         throw var8;
      }

      messageConsumer.close();
   }

   protected void produce(PulsarMessageConsumer messageConsumer) {
      try {
         while(!this.context.isStopped()) {
            Messages messages = messageConsumer.pullMessages();
            this.produceBatchAndAck(messages, messageConsumer);
         }
      } catch (PulsarClientException var3) {
         if (var3.getCause() == null || var3.getCause().getClass() != InterruptedException.class) {
            throw new StageException(PulsarErrors.PULSAR_08, new Object[]{var3.toString(), var3});
         }

         Thread.currentThread().interrupt();
         LOG.debug("Thread {} interrupted", Thread.currentThread().getId());
      }

   }

   protected void produceBatchAndAck(Messages messages, PulsarMessageConsumer messageConsumer) {
      BatchContext batchContext = this.context.startBatch();
      BatchMaker batchMaker = batchContext.getBatchMaker();
      Message lastMessage = null;

      Message message;
      for(Iterator var6 = messages.iterator(); var6.hasNext(); lastMessage = message) {
         message = (Message)var6.next();
         this.createRecordAndPushToBatch(batchMaker, this.context, batchContext, message);
      }

      boolean batchSuccessful = this.context.processBatch(batchContext);
      this.ackMessages(messages, lastMessage, messageConsumer, batchSuccessful);
   }

   protected void ackMessages(Messages messages, Message lastMessage, PulsarMessageConsumer messageConsumer, boolean batchSuccessful) {
      DeliveryGuarantee deliveryGuarantee = this.context.getDeliveryGuarantee();
      boolean mustAck = deliveryGuarantee == DeliveryGuarantee.AT_LEAST_ONCE && batchSuccessful || deliveryGuarantee == DeliveryGuarantee.AT_MOST_ONCE;
      if (!this.context.isPreview() && mustAck) {
         if (this.mustAckAllMessages) {
            messageConsumer.ackAllMessages(messages);
            LOG.debug("All messages acknowledged");
         } else if (lastMessage != null) {
            messageConsumer.ackCumulative(lastMessage);
            LOG.debug("Cumulative acknowledge with the last message in the batch");
         } else {
            LOG.debug("No message acknowledged");
         }
      }

   }

   public void createRecordAndPushToBatch(BatchMaker batchMaker, PushSource.Context context, ToErrorContext toErrorContext, Message message) {
      String messageId = Base64.getEncoder().encodeToString(message.getMessageId().toByteArray());
      boolean oneRecordPerMessage = this.messageConfig.produceSingleRecordPerMessage;

      try {
         List records = ServicesUtil.parseAll(context, toErrorContext, oneRecordPerMessage, messageId, message.getData());
         String topicName = message.getTopicName();
         Map messageProperties = message.getProperties();
         Iterator var10 = records.iterator();

         while(var10.hasNext()) {
            Record currentRecord = (Record)var10.next();
            Record.Header recordHeader = currentRecord.getHeader();
            recordHeader.setAttribute("pulsar.topic", topicName);
            messageProperties.forEach((key, value) -> {
               recordHeader.setAttribute(key, value == null ? "" : value);
            });
            batchMaker.addRecord(currentRecord, new String[0]);
         }
      } catch (StageException var13) {
         switch (context.getOnErrorRecord()) {
            case DISCARD:
            default:
               break;
            case TO_ERROR:
               context.reportError(PulsarErrors.PULSAR_09, new Object[]{messageId, var13.toString(), var13});
               break;
            case STOP_PIPELINE:
               throw var13;
         }
      }

   }
}
