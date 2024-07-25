package com.streamsets.pipeline.lib.jms.config.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jms.config.InitialContextFactory;
import com.streamsets.pipeline.lib.jms.config.JmsErrors;
import com.streamsets.pipeline.lib.jms.config.JmsGroups;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "JMS Connection Verifier",
   description = "Verifies connection to JMS",
   upgraderDef = "upgrader/JmsConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(JmsConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_JMS",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class JmsConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(JmsConnection.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_JMS",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public JmsConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      InitialContextFactory initialContextFactory = new InitialContextFactory();
      ConnectionFactory connectionFactory = null;
      InitialContext initialContext = null;
      Connection jmsConnection = null;

      try {
         Properties contextProperties = new Properties();
         contextProperties.setProperty("java.naming.factory.initial", this.connection.initialContextFactory);
         contextProperties.setProperty("java.naming.provider.url", this.connection.providerURL);
         if (this.connection.initialContextFactory.toLowerCase(Locale.ENGLISH).contains("oracle")) {
            contextProperties.setProperty("db_url", this.connection.providerURL);
         }

         Iterator var7 = this.connection.additionalSecurityProps.iterator();

         while(var7.hasNext()) {
            SecurityPropertyBean props = (SecurityPropertyBean)var7.next();
            contextProperties.put(props.key, props.value.get());
         }

         initialContext = initialContextFactory.create(contextProperties);
      } catch (NamingException var11) {
         LOG.info(Utils.format(JmsErrors.JMS_00.getMessage(), new Object[]{this.connection.initialContextFactory, this.connection.providerURL, var11.toString()}), var11);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "connection.initialContextFactory", JmsErrors.JMS_00, new Object[]{this.connection.initialContextFactory, this.connection.providerURL, var11.toString()}));
      }

      if (issues.isEmpty()) {
         try {
            connectionFactory = (ConnectionFactory)initialContext.lookup(this.connection.connectionFactory);
         } catch (NamingException var9) {
            LOG.info(Utils.format(JmsErrors.JMS_01.getMessage(), new Object[]{this.connection.initialContextFactory, var9.toString()}), var9);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "connection.initialContextFactory", JmsErrors.JMS_01, new Object[]{this.connection.connectionFactory, var9.toString()}));
         }
      }

      if (issues.isEmpty()) {
         try {
            if (this.connection.useCredentials) {
               jmsConnection = connectionFactory.createConnection(this.connection.username.get(), this.connection.password.get());
            } else {
               jmsConnection = connectionFactory.createConnection();
            }

            jmsConnection.close();
         } catch (JMSException var10) {
            if (this.connection.useCredentials) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "connection.connectionFactory", JmsErrors.JMS_03, new Object[]{connectionFactory.getClass().getName(), var10.toString()}));
               LOG.info(Utils.format(JmsErrors.JMS_03.getMessage(), new Object[]{connectionFactory.getClass().getName(), var10.toString()}), var10);
            } else {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(JmsGroups.JMS.name(), "connection.connectionFactory", JmsErrors.JMS_02, new Object[]{connectionFactory.getClass().getName(), var10.toString()}));
               LOG.info(Utils.format(JmsErrors.JMS_02.getMessage(), new Object[]{connectionFactory.getClass().getName(), var10.toString()}), var10);
            }
         }
      }

      return issues;
   }
}
