package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RabbitExchangeConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String name = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Type",
      defaultValue = "DIRECT",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(ExchangeTypeChooserValues.class)
   public ExchangeType type;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Durable",
      defaultValue = "true",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean durable;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Auto-delete",
      defaultValue = "false",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean autoDelete;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Routing Key",
      description = "Leave this blank to default to the Queue Name.",
      defaultValue = "",
      dependsOn = "type",
      triggeredByValue = {"DIRECT", "TOPIC"},
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String routingKey;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Declaration Properties",
      description = "Additional exchange declaration configuration.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map<String, String> declarationProperties;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Binding Properties",
      description = "Additional exchange binding configuration.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map<String, String> bindingProperties;

   public RabbitExchangeConfigBean() {
      this.type = ExchangeType.DIRECT;
      this.durable = true;
      this.autoDelete = false;
      this.routingKey = "";
      this.declarationProperties = new HashMap();
      this.bindingProperties = new HashMap();
   }

   public void init(Stage.Context context, List issues) {
      if (this.name.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.EXCHANGE.name(), "exchanges.name", Errors.RABBITMQ_06, new Object[0]));
      }

   }
}
