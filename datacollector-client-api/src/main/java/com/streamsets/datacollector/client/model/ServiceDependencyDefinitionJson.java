package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModelProperty;
import java.util.Map;

public class ServiceDependencyDefinitionJson {
   private String service;
   private Map<String, String> configuration;

   @ApiModelProperty("")
   @JsonProperty("service")
   public String getService() {
      return this.service;
   }

   public void setService(String service) {
      this.service = service;
   }

   @ApiModelProperty("")
   @JsonProperty("configuration")
   public Map<String, String> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(Map<String, String> configuration) {
      this.configuration = configuration;
   }
}
