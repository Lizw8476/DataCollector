package com.streamsets.pipeline.lib.jms.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.jms.config.connection.JmsConnection;
import java.util.HashMap;
import java.util.Map;

public class BaseJmsConfig {
   public static final String HEADER_PREFIX = "jms.header.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_JMS",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "JMS",
      displayPosition = -500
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
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "UNKNOWN",
      label = "JMS Destination Type",
      description = "Specify the JMS destination type when validation fails with NamingException, destination not found",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   @ValueChooserModel(DestinationTypeChooserValues.class)
   public DestinationType destinationType;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use ClientID",
      description = "Check to specify a clientID for this JMS connection. e.g. Required for Durable Topic Subscriptions",
      displayPosition = 75,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public Boolean useClientID;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Client ID",
      description = "If specified, must be a unique string used by a single JMS connection instance. Required for Durable Topic Subscriptions",
      displayPosition = 77,
      displayMode = DisplayMode.BASIC,
      group = "JMS",
      dependsOn = "useClientID",
      triggeredByValue = {"true"}
   )
   public String clientID;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Additional JMS Configuration Properties",
      description = "Additional properties to pass to the underlying JMS context.",
      displayPosition = 999,
      displayMode = DisplayMode.ADVANCED,
      group = "JMS"
   )
   public Map<String, String> contextProperties;

   public BaseJmsConfig() {
      this.destinationType = DestinationType.UNKNOWN;
      this.useClientID = false;
      this.clientID = null;
      this.contextProperties = new HashMap();
   }
}
