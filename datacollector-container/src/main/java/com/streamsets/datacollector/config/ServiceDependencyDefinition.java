package com.streamsets.datacollector.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.Collections;
import java.util.Map;

public class ServiceDependencyDefinition {
   private final Class service;
   private final Map<String, String> configuration;

   public ServiceDependencyDefinition(Class service, Map configuration) {
      this.service = service;
      this.configuration = Collections.unmodifiableMap(configuration);
   }

   @JsonIgnore
   public Class getServiceClass() {
      return this.service;
   }

   public String getService() {
      return this.getServiceClass().getName();
   }

   public Map<String, String> getConfiguration() {
      return this.configuration;
   }
}
