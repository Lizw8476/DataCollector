package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.jms.config.BaseJmsConfig;

public class JmsSourceConfig extends BaseJmsConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "JMS Destination Name",
      description = "Queue or topic name",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public String destinationName;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "JMS Message Selector",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public String messageSelector;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Durable Subscription",
      description = "Create a durable subscriber",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "JMS"
   )
   public Boolean durableSubscription = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Durable Subscription Name",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "JMS",
      dependsOn = "durableSubscription",
      triggeredByValue = {"true"}
   )
   public String durableSubscriptionName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Prefix All Headers",
      description = "Include all the message headers with the prefix: \"jms.header.\"",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "JMS"
   )
   public boolean prefixAllHeaders = false;
}
