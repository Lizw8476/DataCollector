package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jms.config.JmsErrors;
import com.streamsets.pipeline.lib.jms.config.JmsGroups;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import java.util.ArrayList;
import java.util.List;
import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.Destination;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageConsumer;
import javax.jms.Session;
import javax.jms.Topic;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JmsMessageConsumerImpl implements JmsMessageConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(JmsMessageConsumerImpl.class);
   private static final int POLL_INTERVAL = 100;
   private static final boolean IS_TRACE_ENABLED;
   private final InitialContext initialContext;
   private final ConnectionFactory connectionFactory;
   private final BasicConfig basicConfig;
   private final JmsSourceConfig jmsConfig;
   private final JmsMessageConverter jmsMessageConverter;
   private Connection connection;
   private Session session;
   private Destination destination;
   private MessageConsumer messageConsumer;

   public JmsMessageConsumerImpl(InitialContext initialContext, ConnectionFactory connectionFactory, BasicConfig basicConfig, JmsSourceConfig jmsConfig, JmsMessageConverter jmsMessageConverter) {
      this.initialContext = initialContext;
      this.connectionFactory = connectionFactory;
      this.basicConfig = basicConfig;
      this.jmsConfig = jmsConfig;
      this.jmsMessageConverter = jmsMessageConverter;
   }

   public List init(Source.Context context) {
      List issues = new ArrayList();

      try {
         if (this.jmsConfig.connection.useCredentials) {
            this.connection = this.connectionFactory.createConnection(this.jmsConfig.connection.username.get(), this.jmsConfig.connection.password.get());
         } else {
            this.connection = this.connectionFactory.createConnection();
         }
      } catch (StageException | JMSException var10) {
         if (this.jmsConfig.connection.useCredentials) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.connectionFactory", JmsErrors.JMS_03, new Object[]{this.connectionFactory.getClass().getName(), var10.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_03.getMessage(), new Object[]{this.connectionFactory.getClass().getName(), var10.toString()}), var10);
         } else {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.connectionFactory", JmsErrors.JMS_02, new Object[]{this.connectionFactory.getClass().getName(), var10.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_02.getMessage(), new Object[]{this.connectionFactory.getClass().getName(), var10.toString()}), var10);
         }
      }

      if (issues.isEmpty()) {
         try {
            this.connection.start();
         } catch (JMSException var9) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.connectionFactory", JmsErrors.JMS_04, new Object[]{var9.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_04.getMessage(), new Object[]{var9.toString()}), var9);
         }
      }

      if (issues.isEmpty()) {
         try {
            this.session = this.connection.createSession(true, 0);
         } catch (JMSException var8) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.connectionFactory", JmsErrors.JMS_06, new Object[]{var8.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_06.getMessage(), new Object[]{var8.toString()}), var8);
         }
      }

      if (issues.isEmpty()) {
         try {
            switch (this.jmsConfig.destinationType) {
               case UNKNOWN:
                  this.destination = (Destination)this.initialContext.lookup(this.jmsConfig.destinationName);
                  break;
               case QUEUE:
                  this.destination = this.session.createQueue(this.jmsConfig.destinationName);
                  break;
               case TOPIC:
                  this.destination = this.session.createTopic(this.jmsConfig.destinationName);
                  break;
               default:
                  throw new IllegalArgumentException(Utils.format("Unknown destination type: {}", new Object[]{this.jmsConfig.destinationType}));
            }
         } catch (NamingException | JMSException var7) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.destinationName", JmsErrors.JMS_05, new Object[]{this.jmsConfig.destinationName, String.valueOf(var7)}));
            LOG.info(Utils.format(JmsErrors.JMS_05.getMessage(), new Object[]{this.jmsConfig.destinationName, String.valueOf(var7)}), var7);
         }
      }

      if (issues.isEmpty()) {
         try {
            String messageSelector = this.jmsConfig.messageSelector;
            boolean durableSubscription = this.jmsConfig.durableSubscription;
            String durableSubscriptionName = this.jmsConfig.durableSubscriptionName;
            if (messageSelector == null) {
               messageSelector = "";
            }

            messageSelector = messageSelector.trim();
            if (durableSubscriptionName == null) {
               durableSubscriptionName = "";
            }

            durableSubscriptionName = durableSubscriptionName.trim();
            if (durableSubscription) {
               this.messageConsumer = this.session.createDurableSubscriber((Topic)this.destination, durableSubscriptionName, messageSelector.isEmpty() ? null : messageSelector, false);
            } else {
               this.messageConsumer = this.session.createConsumer(this.destination, messageSelector.isEmpty() ? null : messageSelector);
            }
         } catch (JMSException var6) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.connectionFactory", JmsErrors.JMS_11, new Object[]{var6.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_11.getMessage(), new Object[]{var6.toString()}), var6);
         }
      }

      return issues;
   }

   public int take(BatchMaker batchMaker, Source.Context context, int batchSize, long messageIndex) {
      long start = System.currentTimeMillis();
      int numMessagesConsumed = 0;

      while(System.currentTimeMillis() - start < (long)this.basicConfig.maxWaitTime && numMessagesConsumed < batchSize) {
         if (IS_TRACE_ENABLED) {
            LOG.trace("Attempting to take up to '{}' messages", batchSize - numMessagesConsumed);
         }

         try {
            Message message = (Message)context.remoteIdleCall(() -> {
               return this.messageConsumer.receive(100L);
            }, (i) -> {
               return i == null;
            }, "Poll interval of at most {}ms waiting for messages.", new Object[]{100});
            if (message != null) {
               if (IS_TRACE_ENABLED) {
                  LOG.trace("Got message: {}", message);
               }

               String messageId = this.jmsConfig.destinationName + "::" + messageIndex;
               int consumed = this.jmsMessageConverter.convert(batchMaker, context, messageId, message);
               messageIndex += (long)consumed;
               numMessagesConsumed += consumed;
            }
         } catch (RuntimeException var12) {
            throw new StageException(JmsErrors.JMS_07, new Object[]{var12.toString(), var12});
         }
      }

      return numMessagesConsumed;
   }

   public void commit() {
      try {
         this.session.commit();
      } catch (JMSException var2) {
         throw new StageException(JmsErrors.JMS_08, new Object[]{var2.toString(), var2});
      }
   }

   public void rollback() {
      try {
         this.session.rollback();
      } catch (JMSException var2) {
         throw new StageException(JmsErrors.JMS_09, new Object[]{var2.toString(), var2});
      }
   }

   public void close() {
      if (this.session != null) {
         try {
            this.session.close();
         } catch (JMSException var3) {
            LOG.warn("Error closing session: {}", var3.getMessage());
         }
      }

      if (this.connection != null) {
         try {
            this.connection.close();
         } catch (JMSException var2) {
            LOG.warn("Error closing connection: {}", var2.getMessage());
         }
      }

   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
   }
}
