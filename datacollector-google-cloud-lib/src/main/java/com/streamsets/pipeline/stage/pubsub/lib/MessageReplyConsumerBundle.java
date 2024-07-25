package com.streamsets.pipeline.stage.pubsub.lib;

import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.pubsub.v1.PubsubMessage;

public class MessageReplyConsumerBundle {
   private final PubsubMessage message;
   private final AckReplyConsumer consumer;

   public MessageReplyConsumerBundle(PubsubMessage message, AckReplyConsumer consumer) {
      this.message = message;
      this.consumer = consumer;
   }

   public PubsubMessage getMessage() {
      return this.message;
   }

   public AckReplyConsumer getConsumer() {
      return this.consumer;
   }
}
