package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.util.Configuration;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class ConfigurationInjector implements Factory<Configuration> {
   public static final String CONFIGURATION = "configuration";
   private Configuration configuration;

   @Inject
   public ConfigurationInjector(HttpServletRequest request) {
      this.configuration = (Configuration)request.getServletContext().getAttribute("configuration");
   }

   public Configuration provide() {
      return this.configuration;
   }

   public void dispose(Configuration configuration) {
   }
}
