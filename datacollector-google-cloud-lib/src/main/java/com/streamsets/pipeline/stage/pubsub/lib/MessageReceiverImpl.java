package com.streamsets.pipeline.stage.pubsub.lib;

import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.cloud.pubsub.v1.MessageReceiver;
import com.google.pubsub.v1.PubsubMessage;
import java.util.concurrent.SynchronousQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageReceiverImpl implements MessageReceiver {
   private static final Logger LOG = LoggerFactory.getLogger(MessageReceiverImpl.class);
   private final SynchronousQueue messages;

   public MessageReceiverImpl(SynchronousQueue messages) {
      LOG.info("Created new MessageReceiver");
      this.messages = messages;
   }

   public void receiveMessage(PubsubMessage message, AckReplyConsumer consumer) {
      try {
         this.messages.put(new MessageReplyConsumerBundle(message, consumer));
      } catch (InterruptedException var4) {
         LOG.warn("Thread interrupted while trying to enqueue message with id '{}'. Sending nack. Message will be re-received", message.getMessageId());
         consumer.nack();
         Thread.currentThread().interrupt();
      }

   }
}
