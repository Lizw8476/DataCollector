package com.streamsets.pipeline.lib.eventhubs;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class EventHubConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Namespace Name",
      defaultValue = "",
      description = "Namespace that contains the event hub",
      displayPosition = 10,
      group = "EVENT_HUB"
   )
   public String namespaceName = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Event Hub Name",
      defaultValue = "",
      description = "",
      displayPosition = 20,
      group = "EVENT_HUB"
   )
   public String eventHubName = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Shared Access Policy Name",
      defaultValue = "",
      description = "Name of a shared access policy associated with the namespace",
      displayPosition = 30,
      group = "EVENT_HUB"
   )
   public String sasKeyName = "";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Connection String Key",
      defaultValue = "",
      description = "One of the connection string key values associated with the policy",
      displayPosition = 40,
      group = "EVENT_HUB"
   )
   public CredentialValue sasKey = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use AMQP over WebSockets",
      defaultValue = "false",
      description = "Enable AMQP over WebSockets for proxy support ",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "EVENT_HUB"
   )
   public boolean useWebSockets = false;
}
