package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class RabbitAdvancedConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Automatic Recovery Enabled",
      defaultValue = "true",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean automaticRecoveryEnabled = true;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Network Recovery Interval",
      description = "How long automatic recovery will wait before attempting to reconnect, in ms",
      defaultValue = "5000",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int networkRecoveryInterval = 5000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connection Timeout (ms)",
      defaultValue = "0",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int connectionTimeout = 60000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Handshake Timeout (ms)",
      defaultValue = "10000",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int handshakeTimeout = 10000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Shutdown Timeout (ms)",
      defaultValue = "10000",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int shutdownTimeout = 10000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Heartbeat Timeout (secs)",
      description = "Heartbeat timeout in seconds. Zero disables heartbeats",
      defaultValue = "0",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int heartbeatInterval = 60;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Frame Size (bytes)",
      description = "Zero for no limit",
      defaultValue = "0",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int frameMax = 0;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Channel Number",
      description = "Zero for no limit",
      defaultValue = "0",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      group = "#0"
   )
   public int channelMax = 2047;
}
