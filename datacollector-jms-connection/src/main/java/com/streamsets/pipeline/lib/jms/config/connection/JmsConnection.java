package com.streamsets.pipeline.lib.jms.config.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.List;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "JMS",
   type = "STREAMSETS_JMS",
   description = "Connects to JMS",
   version = 1,
   upgraderDef = "upgrader/JmsConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(JmsConnectionGroups.class)
public class JmsConnection {
   public static final String TYPE = "STREAMSETS_JMS";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "JMS Initial Context Factory",
      description = "ActiveMQ example: org.apache.activemq.jndi.ActiveMQInitialContextFactory",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public String initialContextFactory;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "JNDI Connection Factory",
      description = "ActiveMQ example: ConnectionFactory",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public String connectionFactory;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "JMS Provider URL",
      description = "ActiveMQ example: tcp://mqserver:61616",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public String providerURL;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Credentials",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS",
      defaultValue = "true"
   )
   public boolean useCredentials;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS",
      dependsOn = "useCredentials",
      triggeredByValue = {"true"}
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS",
      dependsOn = "useCredentials",
      triggeredByValue = {"true"}
   )
   public CredentialValue password;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Additional Security Properties",
      description = "Key-value pairs appended to the additional configs in the stage. These properties take precedence over those defined in additional stage properties.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   @ListBeanModel
   public List additionalSecurityProps = new ArrayList();
}
