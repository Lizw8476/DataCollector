package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;

public class HTTPBasicConfig extends BasicConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "100000",
      label = "Max Batch Processing Time (ms)",
      description = "The maximum time the processor has to completely process the records from a batch else sends the remaining records to Error",
      displayPosition = 1010,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int maxWaitTime = 100000;
}
