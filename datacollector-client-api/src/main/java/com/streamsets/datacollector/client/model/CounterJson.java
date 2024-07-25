package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class CounterJson {
   private Long count = null;

   @ApiModelProperty("")
   @JsonProperty("count")
   public Long getCount() {
      return this.count;
   }

   public void setCount(Long count) {
      this.count = count;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class CounterJson {\n");
      sb.append("    count: ").append(StringUtil.toIndentedString(this.count)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
