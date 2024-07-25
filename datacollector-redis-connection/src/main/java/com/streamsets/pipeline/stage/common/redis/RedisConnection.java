package com.streamsets.pipeline.stage.common.redis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Redis",
   type = "STREAMSETS_REDIS",
   description = "Connects to Redis",
   version = 1,
   upgraderDef = "upgrader/RedisConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(RedisConnectionGroups.class)
public class RedisConnection {
   public static final String TYPE = "STREAMSETS_REDIS";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "URI",
      description = "Use format redis://[:password@]host:port[/[database]]",
      displayPosition = 10,
      group = "#0"
   )
   public String uri = "redis://:password@localhost:6379/0";
}
