package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

public class ServiceConfigurationJson {
   private String service = null;
   private int serviceVersion;
   private List<ConfigConfigurationJson> configuration = new ArrayList();

   @ApiModelProperty("")
   @JsonProperty("service")
   public String getService() {
      return this.service;
   }

   public void setServiceName(String serviceName) {
      this.service = serviceName;
   }

   @ApiModelProperty("")
   @JsonProperty("serviceVersion")
   public int getServiceVersion() {
      return this.serviceVersion;
   }

   public void setServiceVersion(int serviceVersion) {
      this.serviceVersion = serviceVersion;
   }

   @ApiModelProperty("")
   @JsonProperty("configuration")
   public List<ConfigConfigurationJson> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(List<ConfigConfigurationJson> configuration) {
      this.configuration = configuration;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ServiceConfigurationJson {\n");
      sb.append("    service: ").append(StringUtil.toIndentedString(this.service)).append("\n");
      sb.append("    serviceVersion: ").append(StringUtil.toIndentedString(this.serviceVersion)).append("\n");
      sb.append("    configuration: ").append(StringUtil.toIndentedString(this.configuration)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
