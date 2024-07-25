package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.lib.jms.config.InitialContextFactory;
import com.streamsets.pipeline.lib.jms.config.JmsErrors;
import com.streamsets.pipeline.lib.jms.config.JmsGroups;
import com.streamsets.pipeline.lib.jms.config.connection.SecurityPropertyBean;
import com.streamsets.pipeline.stage.utils.JmsUtil;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import javax.jms.ConnectionFactory;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JmsTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(JmsTarget.class);
   private static final String JMS_TARGET_CONFIG_INITIAL_CTX_FACTORY = "jmsTargetConfig.initialContextFactory";
   private final JmsTargetConfig jmsTargetConfig;
   private final JmsMessageProducerFactory jmsMessageProducerFactory;
   private final InitialContextFactory initialContextFactory;
   private JmsMessageProducer jmsMessageProducer;
   private ConnectionFactory connectionFactory;
   private int messagesSent;

   public JmsTarget(JmsTargetConfig jmsTargetConfig, JmsMessageProducerFactory jmsMessageProducerFactory, InitialContextFactory initialContextFactory) {
      this.jmsTargetConfig = jmsTargetConfig;
      this.jmsMessageProducerFactory = jmsMessageProducerFactory;
      this.initialContextFactory = initialContextFactory;
      this.messagesSent = 0;
   }

   public List init() {
      List issues = super.init();
      InitialContext initialContext = null;

      try {
         Properties contextProperties = new Properties();
         contextProperties.setProperty("java.naming.factory.initial", this.jmsTargetConfig.connection.initialContextFactory);
         contextProperties.setProperty("java.naming.provider.url", this.jmsTargetConfig.connection.providerURL);
         if (this.jmsTargetConfig.connection.initialContextFactory.toLowerCase(Locale.ENGLISH).contains("oracle")) {
            contextProperties.setProperty("db_url", this.jmsTargetConfig.connection.providerURL);
         }

         contextProperties.putAll(this.jmsTargetConfig.contextProperties);
         Iterator var4 = this.jmsTargetConfig.connection.additionalSecurityProps.iterator();

         while(var4.hasNext()) {
            SecurityPropertyBean props = (SecurityPropertyBean)var4.next();
            contextProperties.put(props.key, props.value.get());
         }

         initialContext = this.initialContextFactory.create(contextProperties);
      } catch (NamingException var7) {
         LOG.info(Utils.format(JmsErrors.JMS_00.getMessage(), new Object[]{this.jmsTargetConfig.connection.initialContextFactory, this.jmsTargetConfig.connection.providerURL, var7.toString()}), var7);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "jmsTargetConfig.initialContextFactory", JmsErrors.JMS_00, new Object[]{this.jmsTargetConfig.connection.initialContextFactory, this.jmsTargetConfig.connection.providerURL, var7.toString()}));
      }

      if (issues.isEmpty() && initialContext != null) {
         try {
            this.connectionFactory = (ConnectionFactory)initialContext.lookup(this.jmsTargetConfig.connection.connectionFactory);
         } catch (NamingException var6) {
            LOG.info(Utils.format(JmsErrors.JMS_01.getMessage(), new Object[]{this.jmsTargetConfig.connection.initialContextFactory, var6.toString()}), var6);
            issues.add(((Target.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "jmsTargetConfig.initialContextFactory", JmsErrors.JMS_01, new Object[]{this.jmsTargetConfig.connection.connectionFactory, var6.toString()}));
         }
      }

      if (issues.isEmpty()) {
         this.jmsMessageProducer = this.jmsMessageProducerFactory.create(initialContext, this.connectionFactory, this.jmsTargetConfig, this.getContext());
         issues.addAll(this.jmsMessageProducer.init((Target.Context)this.getContext()));
      }

      if (issues.isEmpty()) {
         JmsUtil.publishLineageEvent(this.getContext(), this.jmsTargetConfig.connection.providerURL, this.jmsTargetConfig.destinationName, LineageEventType.ENTITY_WRITTEN, "JMS_Producer");
      }

      return issues;
   }

   public void write(Batch batch) {
      this.messagesSent += this.jmsMessageProducer.put(batch);
      this.jmsMessageProducer.commit();
      LOG.debug("{}::{}", this.jmsTargetConfig.destinationName, this.messagesSent);
   }

   public void destroy() {
      if (this.jmsMessageProducer != null) {
         this.jmsMessageProducer.close();
      }

      super.destroy();
   }
}
