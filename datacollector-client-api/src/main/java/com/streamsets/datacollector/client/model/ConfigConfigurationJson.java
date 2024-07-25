package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class ConfigConfigurationJson {
   private String name = null;
   private Object value = null;

   @ApiModelProperty("")
   @JsonProperty("name")
   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   @ApiModelProperty("")
   @JsonProperty("value")
   public Object getValue() {
      return this.value;
   }

   public void setValue(Object value) {
      this.value = value;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ConfigConfigurationJson {\n");
      sb.append("    name: ").append(StringUtil.toIndentedString(this.name)).append("\n");
      sb.append("    value: ").append(StringUtil.toIndentedString(this.value)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
