package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.rabbitmq.RabbitConnection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class BaseRabbitConfigBean {
   @ConfigDefBean(
      groups = {"QUEUE"}
   )
   public RabbitQueueConfigBean queue = new RabbitQueueConfigBean();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Bindings",
      description = "Optional list of exchange bindings.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "EXCHANGE"
   )
   @ListBeanModel
   public List exchanges = new ArrayList();
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "",
      label = "Additional Client Configuration",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public Map rabbitmqProperties = new HashMap();
   @ConfigDefBean(
      groups = {"ADVANCED"}
   )
   public RabbitAdvancedConfigBean advanced = new RabbitAdvancedConfigBean();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_RABBITMQ",
      label = "Connection",
      displayPosition = -500,
      group = "#0",
      defaultValue = "MANUAL"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public RabbitConnection connection;

   public void init(Stage.Context context, List issues) {
      Iterator var3 = this.exchanges.iterator();

      while(var3.hasNext()) {
         RabbitExchangeConfigBean exchange = (RabbitExchangeConfigBean)var3.next();
         exchange.init(context, issues);
      }

   }
}
