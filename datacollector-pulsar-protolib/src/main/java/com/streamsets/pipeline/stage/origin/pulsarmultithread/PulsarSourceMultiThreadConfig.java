package com.streamsets.pipeline.stage.origin.pulsarmultithread;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarSourceConfig;

public class PulsarSourceMultiThreadConfig extends PulsarSourceConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of threads to allocate for consuming all topics. Every thread will connect as a different consumer for the same subscription",
      displayPosition = 50,
      group = "PULSAR",
      min = 1L
   )
   public int numberOfThreads;
}
