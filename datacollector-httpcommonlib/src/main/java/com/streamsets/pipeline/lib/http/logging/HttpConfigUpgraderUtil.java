package com.streamsets.pipeline.lib.http.logging;

import com.streamsets.pipeline.api.Config;
import java.util.List;

public abstract class HttpConfigUpgraderUtil {
   public static void addDefaultRequestLoggingConfigs(List configs, String pathToJerseyClientConfigBean) {
      String newConfigBeanPath = String.format("%s.requestLoggingConfig", pathToJerseyClientConfigBean);
      configs.add(new Config(String.format("%s.%s", newConfigBeanPath, "enableRequestLogging"), false));
      configs.add(new Config(String.format("%s.logLevel", newConfigBeanPath), "FINE"));
      configs.add(new Config(String.format("%s.verbosity", newConfigBeanPath), VerbosityChooserValues.DEFAULT_VERBOSITY));
      configs.add(new Config(String.format("%s.maxEntitySize", newConfigBeanPath), 0));
   }
}
