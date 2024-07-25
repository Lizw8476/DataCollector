package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApiModel(
   description = ""
)
public class IssueJson {
   private String message = null;
   private String level = null;
   private String instanceName = null;
   private String serviceName = null;
   private String configGroup = null;
   private String configName = null;
   private Map<String, Object> additionalInfo = new HashMap<>();
   private long count;
   private List<AntennaDoctorMessageJson> antennaDoctorMessages = new ArrayList<>();

   @ApiModelProperty("")
   @JsonProperty("message")
   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   @ApiModelProperty("")
   @JsonProperty("level")
   public String getLevel() {
      return this.level;
   }

   public void setLevel(String level) {
      this.level = level;
   }

   @ApiModelProperty("")
   @JsonProperty("instanceName")
   public String getInstanceName() {
      return this.instanceName;
   }

   public void setInstanceName(String instanceName) {
      this.instanceName = instanceName;
   }

   @ApiModelProperty("")
   @JsonProperty("serviceName")
   public String getServiceName() {
      return this.serviceName;
   }

   public void setServiceName(String serviceName) {
      this.serviceName = serviceName;
   }

   @ApiModelProperty("")
   @JsonProperty("configGroup")
   public String getConfigGroup() {
      return this.configGroup;
   }

   public void setConfigGroup(String configGroup) {
      this.configGroup = configGroup;
   }

   @ApiModelProperty("")
   @JsonProperty("configName")
   public String getConfigName() {
      return this.configName;
   }

   public void setConfigName(String configName) {
      this.configName = configName;
   }

   @ApiModelProperty("")
   @JsonProperty("additionalInfo")
   public Map getAdditionalInfo() {
      return this.additionalInfo;
   }

   public void setAdditionalInfo(Map additionalInfo) {
      this.additionalInfo = additionalInfo;
   }

   @ApiModelProperty("")
   @JsonProperty("count")
   public long getCount() {
      return this.count;
   }

   public void setCount(long count) {
      this.count = count;
   }

   @ApiModelProperty("")
   @JsonProperty("antennaDoctorMessages")
   public List getAntennaDoctorMessages() {
      return this.antennaDoctorMessages;
   }

   public void setAntennaDoctorMessages(List antennaDoctorMessages) {
      this.antennaDoctorMessages = antennaDoctorMessages;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class IssueJson {\n");
      sb.append("    message: ").append(StringUtil.toIndentedString(this.message)).append("\n");
      sb.append("    level: ").append(StringUtil.toIndentedString(this.level)).append("\n");
      sb.append("    instanceName: ").append(StringUtil.toIndentedString(this.instanceName)).append("\n");
      sb.append("    serviceName: ").append(StringUtil.toIndentedString(this.serviceName)).append("\n");
      sb.append("    configGroup: ").append(StringUtil.toIndentedString(this.configGroup)).append("\n");
      sb.append("    configName: ").append(StringUtil.toIndentedString(this.configName)).append("\n");
      sb.append("    additionalInfo: ").append(StringUtil.toIndentedString(this.additionalInfo)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
