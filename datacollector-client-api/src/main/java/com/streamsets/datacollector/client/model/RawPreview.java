package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class RawPreview {
   private String mimeType = null;
   private String previewData = null;

   @ApiModelProperty("")
   @JsonProperty("mimeType")
   public String getMimeType() {
      return this.mimeType;
   }

   public void setMimeType(String mimeType) {
      this.mimeType = mimeType;
   }

   @ApiModelProperty("")
   @JsonProperty("previewData")
   public String getPreviewData() {
      return this.previewData;
   }

   public void setPreviewData(String previewData) {
      this.previewData = previewData;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class RawPreview {\n");
      sb.append("    mimeType: ").append(StringUtil.toIndentedString(this.mimeType)).append("\n");
      sb.append("    previewData: ").append(StringUtil.toIndentedString(this.previewData)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
