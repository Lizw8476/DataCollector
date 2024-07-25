package com.streamsets.pipeline.stage.pubsub.origin;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class PubSubAdvancedConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Number of Subscribers",
      description = "Can be configured to spawn multiple Subscribers",
      defaultValue = "1",
      min = 1L,
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int numSubscribers;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Subscriber Thread Pool Size",
      description = "Size of the thread pool per Subscriber.",
      defaultValue = "1",
      min = 1L,
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int numThreadsPerSubscriber;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Custom Endpoint",
      description = "Optional <host>:<port> formatted endpoint, for example to test against a Pub/Sub emulator.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String customEndpoint;
}
