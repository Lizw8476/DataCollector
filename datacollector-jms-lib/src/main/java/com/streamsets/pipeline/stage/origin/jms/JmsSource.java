package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.lib.jms.config.InitialContextFactory;
import com.streamsets.pipeline.lib.jms.config.JmsErrors;
import com.streamsets.pipeline.lib.jms.config.JmsGroups;
import com.streamsets.pipeline.lib.jms.config.connection.SecurityPropertyBean;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.utils.JmsUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import javax.jms.ConnectionFactory;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JmsSource extends BaseSource implements OffsetCommitter {
   private static final Logger LOG = LoggerFactory.getLogger(JmsSource.class);
   private final BasicConfig basicConfig;
   private final JmsSourceConfig jmsConfig;
   private final JmsMessageConsumerFactory jmsMessageConsumerFactory;
   private final JmsMessageConverter jmsMessageConverter;
   private final InitialContextFactory initialContextFactory;
   private JmsMessageConsumer jmsMessageConsumer;
   private InitialContext initialContext;
   private ConnectionFactory connectionFactory;
   private long messagesConsumed;
   private boolean checkBatchSize = true;

   public JmsSource(BasicConfig basicConfig, JmsSourceConfig jmsConfig, JmsMessageConsumerFactory jmsMessageConsumerFactory, JmsMessageConverter jmsMessageConverter, InitialContextFactory initialContextFactory) {
      this.basicConfig = basicConfig;
      this.jmsConfig = jmsConfig;
      this.jmsMessageConsumerFactory = jmsMessageConsumerFactory;
      this.jmsMessageConverter = jmsMessageConverter;
      this.initialContextFactory = initialContextFactory;
      this.messagesConsumed = 0L;
   }

   protected List init() {
      List issues = new ArrayList();

      try {
         Properties contextProperties = new Properties();
         contextProperties.setProperty("java.naming.factory.initial", this.jmsConfig.connection.initialContextFactory);
         contextProperties.setProperty("java.naming.provider.url", this.jmsConfig.connection.providerURL);
         if (this.jmsConfig.connection.initialContextFactory.toLowerCase(Locale.ENGLISH).contains("oracle")) {
            contextProperties.setProperty("db_url", this.jmsConfig.connection.providerURL);
         }

         contextProperties.putAll(this.jmsConfig.contextProperties);
         if (this.jmsConfig.clientID != null) {
            contextProperties.setProperty("clientID", this.jmsConfig.clientID);
         }

         Iterator var3 = this.jmsConfig.connection.additionalSecurityProps.iterator();

         while(var3.hasNext()) {
            SecurityPropertyBean props = (SecurityPropertyBean)var3.next();
            contextProperties.put(props.key, props.value.get());
         }

         this.initialContext = this.initialContextFactory.create(contextProperties);
      } catch (NamingException var6) {
         LOG.info(Utils.format(JmsErrors.JMS_00.getMessage(), new Object[]{this.jmsConfig.connection.initialContextFactory, this.jmsConfig.connection.providerURL, var6.toString()}), var6);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.initialContextFactory", JmsErrors.JMS_00, new Object[]{this.jmsConfig.connection.initialContextFactory, this.jmsConfig.connection.providerURL, var6.toString()}));
      }

      if (issues.isEmpty()) {
         try {
            this.connectionFactory = (ConnectionFactory)this.initialContext.lookup(this.jmsConfig.connection.connectionFactory);
         } catch (NamingException var5) {
            LOG.info(Utils.format(JmsErrors.JMS_01.getMessage(), new Object[]{this.jmsConfig.connection.initialContextFactory, var5.toString()}), var5);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "jmsConfig.initialContextFactory", JmsErrors.JMS_01, new Object[]{this.jmsConfig.connection.connectionFactory, var5.toString()}));
         }
      }

      if (issues.isEmpty()) {
         this.jmsMessageConsumer = this.jmsMessageConsumerFactory.create(this.initialContext, this.connectionFactory, this.basicConfig, this.jmsConfig, this.jmsMessageConverter);
         issues.addAll(this.jmsMessageConsumer.init((Source.Context)this.getContext()));
      }

      issues.addAll(this.jmsMessageConverter.init((Source.Context)this.getContext()));
      if (issues.isEmpty()) {
         JmsUtil.publishLineageEvent(this.getContext(), this.jmsConfig.connection.providerURL, this.jmsConfig.durableSubscriptionName, LineageEventType.ENTITY_READ, "JMS_Consumer");
      }

      return issues;
   }

   public void destroy() {
      if (this.jmsMessageConsumer != null) {
         this.jmsMessageConsumer.close();
      }

      super.destroy();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) {
      int batchSize = Math.min(this.basicConfig.maxBatchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.basicConfig.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(JmsErrors.JMS_30, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      this.messagesConsumed += (long)this.jmsMessageConsumer.take(batchMaker, (Source.Context)this.getContext(), batchSize, this.messagesConsumed);
      return Utils.format("{}::{}", new Object[]{this.jmsConfig.destinationName, this.messagesConsumed});
   }

   public void commit(String offset) {
      this.jmsMessageConsumer.commit();
   }

   public void rollback() {
      try {
         if (this.jmsMessageConsumer != null) {
            this.jmsMessageConsumer.rollback();
         }
      } catch (Exception var2) {
         LOG.warn("Rollback failed: {}", var2.toString());
      }

   }
}
