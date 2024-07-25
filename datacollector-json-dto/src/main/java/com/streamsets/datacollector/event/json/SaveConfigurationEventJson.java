package com.streamsets.datacollector.event.json;

import java.util.Map;

public class SaveConfigurationEventJson implements EventJson {
   Map<String, String> configuration;

   public Map<String, String> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(Map<String, String> configuration) {
      this.configuration = configuration;
   }
}
