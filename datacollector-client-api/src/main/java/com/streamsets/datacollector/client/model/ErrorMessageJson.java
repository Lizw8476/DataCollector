package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class ErrorMessageJson {
   private String errorCode = null;
   private String nonLocalized = null;
   private String localized = null;
   private Long timestamp = null;

   @ApiModelProperty("")
   @JsonProperty("errorCode")
   public String getErrorCode() {
      return this.errorCode;
   }

   public void setErrorCode(String errorCode) {
      this.errorCode = errorCode;
   }

   @ApiModelProperty("")
   @JsonProperty("nonLocalized")
   public String getNonLocalized() {
      return this.nonLocalized;
   }

   public void setNonLocalized(String nonLocalized) {
      this.nonLocalized = nonLocalized;
   }

   @ApiModelProperty("")
   @JsonProperty("localized")
   public String getLocalized() {
      return this.localized;
   }

   public void setLocalized(String localized) {
      this.localized = localized;
   }

   @ApiModelProperty("")
   @JsonProperty("timestamp")
   public Long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(Long timestamp) {
      this.timestamp = timestamp;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ErrorMessageJson {\n");
      sb.append("    errorCode: ").append(StringUtil.toIndentedString(this.errorCode)).append("\n");
      sb.append("    nonLocalized: ").append(StringUtil.toIndentedString(this.nonLocalized)).append("\n");
      sb.append("    localized: ").append(StringUtil.toIndentedString(this.localized)).append("\n");
      sb.append("    timestamp: ").append(StringUtil.toIndentedString(this.timestamp)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
