package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class RecordJson {
   private HeaderJson header = null;
   private Object value = null;

   @ApiModelProperty("")
   @JsonProperty("header")
   public HeaderJson getHeader() {
      return this.header;
   }

   public void setHeader(HeaderJson header) {
      this.header = header;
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
      sb.append("class RecordJson {\n");
      sb.append("    header: ").append(StringUtil.toIndentedString(this.header)).append("\n");
      sb.append("    value: ").append(StringUtil.toIndentedString(this.value)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
