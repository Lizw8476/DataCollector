package com.streamsets.datacollector.event.dto;

import java.util.Map;

public class SaveConfigurationEvent implements Event {
   Map<String, String> configuration;

   public SaveConfigurationEvent() {
   }

   public SaveConfigurationEvent(Map<String, String> configuration) {
      this.configuration = configuration;
   }

   public Map<String, String> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(Map<String, String> configuration) {
      this.configuration = configuration;
   }
}
