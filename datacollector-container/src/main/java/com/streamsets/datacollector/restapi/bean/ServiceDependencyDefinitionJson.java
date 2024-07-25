package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ServiceDependencyDefinition;
import java.util.Map;

public class ServiceDependencyDefinitionJson {
   ServiceDependencyDefinition serviceDependencyDefinition;

   public ServiceDependencyDefinitionJson(ServiceDependencyDefinition serviceDependencyDefinition) {
      this.serviceDependencyDefinition = serviceDependencyDefinition;
   }

   public String getService() {
      return this.serviceDependencyDefinition.getServiceClass().getName();
   }

   public Map getConfiguration() {
      return this.serviceDependencyDefinition.getConfiguration();
   }
}
