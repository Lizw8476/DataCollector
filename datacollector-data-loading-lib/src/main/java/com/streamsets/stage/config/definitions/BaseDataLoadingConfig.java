package com.streamsets.stage.config.definitions;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public abstract class BaseDataLoadingConfig implements DataLoadingConfigs {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Maximum Connection Threads",
      description = "Number of available threads to create. If set to 0, creates one thread for single-threaded origins or the number of threads that equals the max number of threads for multithreaded pipelines.",
      type = Type.NUMBER,
      defaultValue = "0",
      min = 0L,
      max = 100L,
      displayPosition = 120,
      group = "DESTINATION"
   )
   public int connectionPoolSize;

   public int getNumThreads() {
      return this.connectionPoolSize;
   }
}
