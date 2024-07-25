package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.HashMap;
import java.util.Map;

public class RabbitQueueConfigBean {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Name",
      displayPosition = 10,
      group = "#0"
   )
   public String name = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Durable",
      defaultValue = "true",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean durable = true;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Exclusive",
      defaultValue = "false",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean exclusive = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Auto-delete",
      defaultValue = "false",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean autoDelete = false;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Declaration Properties",
      description = "Additional queue declaration configuration.",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map properties = new HashMap();
}
