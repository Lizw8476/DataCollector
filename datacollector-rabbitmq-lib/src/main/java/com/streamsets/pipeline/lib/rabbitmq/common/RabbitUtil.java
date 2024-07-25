package com.streamsets.pipeline.lib.rabbitmq.common;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.connection.rabbitmq.RabbitConnection;
import com.streamsets.pipeline.lib.rabbitmq.config.BaseRabbitConfigBean;
import com.streamsets.pipeline.lib.rabbitmq.config.Errors;
import com.streamsets.pipeline.lib.rabbitmq.config.Groups;
import com.streamsets.pipeline.lib.rabbitmq.config.RabbitExchangeConfigBean;
import com.streamsets.pipeline.stage.common.DataFormatConfig;
import com.streamsets.pipeline.stage.destination.rabbitmq.BasicPropertiesConfig;
import java.io.IOException;
import java.net.URISyntaxException;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import javax.net.ssl.SSLContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RabbitUtil {
   private static final Logger LOG = LoggerFactory.getLogger(RabbitUtil.class);
   private static final String RABBIT_TLS_CONFIG_PREFIX = "conf.tlsConfig.";
   private static final String RABBIT_DATA_FORMAT_CONFIG_PREFIX = "conf.dataFormatConfig.";

   private RabbitUtil() {
   }

   public static void initRabbitStage(Stage.Context context, BaseRabbitConfigBean conf, DataFormat dataFormat, DataFormatConfig dataFormatConfig, RabbitCxnManager rabbitCxnManager, List issues) {
      conf.init(context, issues);
      if (issues.isEmpty() && conf.connection.tlsConfig.isEnabled()) {
         conf.connection.tlsConfig.init(context, Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      if (!conf.queue.name.isEmpty() && conf.queue.properties.containsKey("x-max-length")) {
         try {
            int queueLength = Integer.parseInt((String)conf.queue.properties.get("x-max-length"));
            conf.queue.properties.put("x-max-length", queueLength);
         } catch (NumberFormatException var8) {
            issues.add(context.createConfigIssue(Groups.QUEUE.name(), "conf.queue.properties", Errors.RABBITMQ_09, new Object[]{conf.queue.properties.get("x-max-length"), "x-max-length cannot be cast as an integer."}));
         }
      }

      if (issues.isEmpty()) {
         try {
            rabbitCxnManager.init(conf);
            initRabbitConf(rabbitCxnManager.getChannel(), conf);
            dataFormatConfig.init(context, dataFormat, Groups.RABBITMQ.name(), "conf.dataFormatConfig.", issues);
         } catch (IllegalArgumentException var9) {
            LOG.error("Configuration Error", var9);
            issues.add(context.createConfigIssue(Groups.RABBITMQ.name(), "conf.uri", Errors.RABBITMQ_03, new Object[]{var9.toString()}));
         } catch (IOException | StageException | TimeoutException var10) {
            LOG.error("Rabbit MQ issue ", var10);
            String reason = var10.getCause() == null ? var10.toString() : var10.getCause().toString();
            issues.add(context.createConfigIssue(Groups.RABBITMQ.name(), "conf.uri", Errors.RABBITMQ_01, new Object[]{reason}));
         }

      }
   }

   public static ConnectionFactory createConnectionFactory(BaseRabbitConfigBean conf) throws StageException {
      RabbitCxnFactoryBuilder builder = (new RabbitCxnFactoryBuilder(conf.connection.uri, conf.connection.credentialsConfig.username.get(), conf.connection.credentialsConfig.password.get(), conf.rabbitmqProperties, conf.connection.tlsConfig.getSslContext())).setConnectionTimeout(conf.advanced.connectionTimeout).setAutomaticRecoveryEnabled(conf.advanced.automaticRecoveryEnabled).setNetworkRecoveryInterval(conf.advanced.networkRecoveryInterval).setHeartbeatInterval(conf.advanced.heartbeatInterval).setHandshakeTimeout(conf.advanced.handshakeTimeout).setShutdownTimeout(conf.advanced.shutdownTimeout).setFrameMax(conf.advanced.frameMax).setChannelMax(conf.advanced.channelMax);
      return builder.build();
   }

   public static ConnectionFactory createConnectionFactory(RabbitConnection conn) {
      RabbitCxnFactoryBuilder builder = new RabbitCxnFactoryBuilder(conn.uri, conn.credentialsConfig.username.get(), conn.credentialsConfig.password.get(), Collections.emptyMap(), conn.tlsConfig.getSslContext());
      return builder.build();
   }

   public static void buildBasicProperties(BasicPropertiesConfig basicPropertiesConfig, Stage.Context context, AMQP.BasicProperties.Builder builder, List issues) {
      if (isNotNullOrEmpty(basicPropertiesConfig.appId)) {
         builder.appId(basicPropertiesConfig.appId);
      }

      if (isNotNullOrEmpty(basicPropertiesConfig.contentEncoding)) {
         builder.contentEncoding(basicPropertiesConfig.contentEncoding);
      }

      if (isNotNullOrEmpty(basicPropertiesConfig.contentType)) {
         builder.contentType(basicPropertiesConfig.contentType);
      }

      if (isNotNullOrEmpty(basicPropertiesConfig.correlationId)) {
         builder.correlationId(basicPropertiesConfig.correlationId);
      }

      builder.deliveryMode(basicPropertiesConfig.deliveryMode.getDeliveryMode());
      if (basicPropertiesConfig.setExpiration) {
         if (basicPropertiesConfig.expiration < 0) {
            LOG.error("Invalid Configuration value for AMQP Basic Properties Expiration", basicPropertiesConfig.expiration);
            issues.add(context.createConfigIssue(Groups.RABBITMQ.name(), "conf.basicPropertiesConfig.expiration", Errors.RABBITMQ_09, new Object[]{basicPropertiesConfig.expiration, "Expiration"}));
            return;
         }

         builder.expiration(String.valueOf(basicPropertiesConfig.expiration));
      }

      if (basicPropertiesConfig.headers != null && !basicPropertiesConfig.headers.isEmpty()) {
         builder.headers(basicPropertiesConfig.headers);
      }

      if (isNotNullOrEmpty(basicPropertiesConfig.messageId)) {
         builder.messageId(basicPropertiesConfig.messageId);
      }

      builder.priority(basicPropertiesConfig.priority.getPriority());
      if (isNotNullOrEmpty(basicPropertiesConfig.replyTo)) {
         builder.replyTo(basicPropertiesConfig.replyTo);
      }

      if (!basicPropertiesConfig.setCurrentTime) {
         if (basicPropertiesConfig.timestamp < 0L) {
            LOG.error("Invalid Configuration value for AMQP Basic Properties TimeStamp", basicPropertiesConfig.timestamp);
            issues.add(context.createConfigIssue(Groups.RABBITMQ.name(), "conf.basicPropertiesConfig.timestamp", Errors.RABBITMQ_09, new Object[]{basicPropertiesConfig.timestamp, "Time Stamp"}));
            return;
         }

         builder.timestamp(new Date(basicPropertiesConfig.timestamp));
      }

      if (isNotNullOrEmpty(basicPropertiesConfig.type)) {
         builder.type(basicPropertiesConfig.type);
      }

      if (isNotNullOrEmpty(basicPropertiesConfig.userId)) {
         builder.userId(basicPropertiesConfig.userId);
      }

   }

   private static void initRabbitConf(Channel channel, BaseRabbitConfigBean conf) throws IOException {
      Iterator var2 = conf.exchanges.iterator();

      RabbitExchangeConfigBean exchange;
      while(var2.hasNext()) {
         exchange = (RabbitExchangeConfigBean)var2.next();
         channel.exchangeDeclare(exchange.name, exchange.type.getValue(), exchange.durable, exchange.autoDelete, exchange.declarationProperties);
      }

      if (!conf.queue.name.isEmpty()) {
         channel.queueDeclare(conf.queue.name, conf.queue.durable, conf.queue.exclusive, conf.queue.autoDelete, conf.queue.properties);
         var2 = conf.exchanges.iterator();

         while(var2.hasNext()) {
            exchange = (RabbitExchangeConfigBean)var2.next();
            bindQueue(channel, conf, exchange);
         }
      }

   }

   private static void bindQueue(Channel channel, BaseRabbitConfigBean conf, RabbitExchangeConfigBean exchange) throws IOException {
      String bindingKey = exchange.routingKey.isEmpty() ? conf.queue.name : exchange.routingKey;
      channel.queueBind(conf.queue.name, exchange.name, bindingKey, exchange.bindingProperties);
   }

   private static boolean isNotNullOrEmpty(String obj) {
      return obj != null && !obj.isEmpty();
   }

   private static class RabbitCxnFactoryBuilder {
      ConnectionFactory factory = null;
      String uri = null;

      public RabbitCxnFactoryBuilder(String uri, String username, String password, Map rabbitmqProperties, SSLContext context) {
         this.factory = new ConnectionFactory();
         this.uri = uri;
         this.factory.setUsername(username);
         this.factory.setPassword(password);
         this.factory.setClientProperties(rabbitmqProperties);
         if (context != null) {
            this.factory.useSslProtocol(context);
         }

      }

      public RabbitCxnFactoryBuilder setConnectionTimeout(int connectionTimeout) {
         this.factory.setConnectionTimeout(connectionTimeout);
         return this;
      }

      public RabbitCxnFactoryBuilder setAutomaticRecoveryEnabled(boolean automaticRecoveryEnabled) {
         this.factory.setAutomaticRecoveryEnabled(automaticRecoveryEnabled);
         return this;
      }

      public RabbitCxnFactoryBuilder setNetworkRecoveryInterval(int networkRecoveryInterval) {
         this.factory.setNetworkRecoveryInterval(networkRecoveryInterval);
         return this;
      }

      public RabbitCxnFactoryBuilder setHeartbeatInterval(int heartbeatInterval) {
         this.factory.setRequestedHeartbeat(heartbeatInterval);
         return this;
      }

      public RabbitCxnFactoryBuilder setHandshakeTimeout(int handshakeTimeout) {
         this.factory.setHandshakeTimeout(handshakeTimeout);
         return this;
      }

      public RabbitCxnFactoryBuilder setShutdownTimeout(int shutdownTimeout) {
         this.factory.setShutdownTimeout(shutdownTimeout);
         return this;
      }

      public RabbitCxnFactoryBuilder setFrameMax(int frameMax) {
         this.factory.setRequestedFrameMax(frameMax);
         return this;
      }

      public RabbitCxnFactoryBuilder setChannelMax(int channelMax) {
         this.factory.setRequestedChannelMax(channelMax);
         return this;
      }

      public ConnectionFactory build() {
         Utils.checkNotNull(this.factory.getUsername(), "username");
         Utils.checkNotNull(this.factory.getPassword(), "password");
         Utils.checkNotNull(this.uri, "uri");

         try {
            this.factory.setUri(this.uri);
         } catch (NoSuchAlgorithmException | KeyManagementException | URISyntaxException var2) {
            RabbitUtil.LOG.error("URI invalid ", var2);
            throw new IllegalArgumentException(var2.getMessage(), var2.getCause());
         }

         return this.factory;
      }
   }
}
