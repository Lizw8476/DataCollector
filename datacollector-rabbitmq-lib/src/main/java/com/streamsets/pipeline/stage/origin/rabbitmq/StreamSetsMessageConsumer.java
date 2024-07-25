package com.streamsets.pipeline.stage.origin.rabbitmq;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.DefaultConsumer;
import com.rabbitmq.client.Envelope;
import com.rabbitmq.client.ShutdownSignalException;
import java.util.concurrent.TransferQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StreamSetsMessageConsumer extends DefaultConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(StreamSetsMessageConsumer.class);
   private final TransferQueue records;

   public StreamSetsMessageConsumer(Channel channel, TransferQueue records) {
      super(channel);
      this.records = records;
   }

   public void handleDelivery(String consumerTag, Envelope envelope, AMQP.BasicProperties properties, byte[] body) {
      try {
         this.records.transfer(new RabbitMessage(consumerTag, envelope, properties, body));
      } catch (InterruptedException var6) {
      }

   }

   public void handleShutdownSignal(String consumerTag, ShutdownSignalException sig) {
      super.handleShutdownSignal(consumerTag, sig);
   }
}
