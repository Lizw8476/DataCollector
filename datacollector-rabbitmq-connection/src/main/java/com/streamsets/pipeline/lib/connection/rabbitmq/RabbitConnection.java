package com.streamsets.pipeline.lib.connection.rabbitmq;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.stage.common.CredentialsConfig;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "RabbitMQ",
   type = "STREAMSETS_RABBITMQ",
   description = "Connects to RabbitMQ",
   version = 1,
   upgraderDef = "upgrader/RabbitConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(RabbitConnectionGroups.class)
public class RabbitConnection {
   public static final String TYPE = "STREAMSETS_RABBITMQ";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "URI",
      defaultValue = "amqp://",
      description = "RabbitMQ URI e.g. amqp://host:port/virtualhost",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String uri = "amqp://";
   @ConfigDefBean(
      groups = {"RABBITMQ"}
   )
   public CredentialsConfig credentialsConfig = new CredentialsConfig();
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig = new TlsConfigBean();
}
