package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class Gauge {
   private Object value = null;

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
      sb.append("class Gauge {\n");
      sb.append("    value: ").append(StringUtil.toIndentedString(this.value)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
