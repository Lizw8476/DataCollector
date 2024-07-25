package com.streamsets.pipeline.stage.processor.waitForJobCompletion;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.config.ControlHubConfig;

public class WaitForJobCompletionConfig {
   @ConfigDefBean(
      groups = {"JOB", "CREDENTIALS", "HTTP", "PROXY", "TLS", "LOGGING"}
   )
   public ControlHubConfig controlHubConfig = new ControlHubConfig();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      label = "Status Check Interval",
      description = "Milliseconds to wait between job status checks",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB",
      min = 0L,
      max = 2147483647L
   )
   public int waitTime;
}
