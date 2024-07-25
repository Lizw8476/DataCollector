package com.streamsets.pipeline.stage.origin.rabbitmq;

import com.rabbitmq.client.BasicProperties;
import com.rabbitmq.client.Envelope;

public class RabbitMessage {
   private final String consumerTag;
   private final Envelope envelope;
   private final BasicProperties properties;
   private final byte[] body;

   public RabbitMessage(String consumerTag, Envelope envelope, BasicProperties properties, byte[] body) {
      this.consumerTag = consumerTag;
      this.envelope = envelope;
      this.properties = properties;
      this.body = body;
   }

   public String getConsumerTag() {
      return this.consumerTag;
   }

   public Envelope getEnvelope() {
      return this.envelope;
   }

   public BasicProperties getProperties() {
      return this.properties;
   }

   public byte[] getBody() {
      return this.body;
   }
}
