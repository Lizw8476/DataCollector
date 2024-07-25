package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.http.logging.RequestLoggingConfigBean;

public class HttpClientConfigBean {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connection Timeout (ms)",
      defaultValue = "10000",
      description = "HTTP connection timeout in milliseconds. Use 0 for no timeout.",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int connectTimeoutMillis = 10000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Read Timeout (ms)",
      defaultValue = "10000",
      description = "HTTP read timeout in milliseconds. Use 0 for no timeout.",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int readTimeoutMillis = 10000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Parallel Requests",
      defaultValue = "1",
      description = "Maximum number of requests to make in parallel",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int numThreads = 1;
   @ConfigDefBean(
      groups = {"#3"}
   )
   public RequestLoggingConfigBean requestLoggingConfig = new RequestLoggingConfigBean();
}
