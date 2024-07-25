package com.streamsets.datacollector.runner;

import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegate;

public class StageLibraryDelegateContext implements StageLibraryDelegate.Context {
   private static final String CONF_PREFIX = "delegate.conf_";
   private final Configuration configuration;

   public StageLibraryDelegateContext(Configuration configuration) {
      this.configuration = configuration;
   }

   public String getConfig(String configName) {
      return this.configuration.get("delegate.conf_" + configName, null);
   }
}
