package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class ConnectionConfigurationJson {
   private String type = null;
   private String version = null;
   private List<ConfigConfigurationJson> configuration = new ArrayList();

   @ApiModelProperty("")
   @JsonProperty("type")
   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   @ApiModelProperty("")
   @JsonProperty("version")
   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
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
      sb.append("class ConnectionConfigurationJson {\n");
      sb.append("    type: ").append(StringUtil.toIndentedString(this.type)).append("\n");
      sb.append("    version: ").append(StringUtil.toIndentedString(this.version)).append("\n");
      sb.append("    configuration: ").append(StringUtil.toIndentedString(this.configuration)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
