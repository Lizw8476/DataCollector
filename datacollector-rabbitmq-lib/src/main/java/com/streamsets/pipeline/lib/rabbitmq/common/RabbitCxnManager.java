package com.streamsets.pipeline.lib.rabbitmq.common;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.rabbitmq.config.BaseRabbitConfigBean;
import java.io.IOException;
import java.util.concurrent.TimeoutException;

public class RabbitCxnManager {
   private Connection connection = null;
   private Channel channel = null;

   public void init(BaseRabbitConfigBean conf) throws IOException, StageException, TimeoutException {
      ConnectionFactory connectionFactory = RabbitUtil.createConnectionFactory(conf);
      this.connection = connectionFactory.newConnection();
      this.channel = this.connection.createChannel();
   }

   public Channel getChannel() {
      return this.channel;
   }

   public boolean checkConnected() {
      return this.channel.isOpen() && this.connection.isOpen();
   }

   public void close() throws IOException, TimeoutException {
      if (this.channel != null) {
         this.channel.close();
      }

      if (this.connection != null) {
         this.connection.close();
      }

   }
}
