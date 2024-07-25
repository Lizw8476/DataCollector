package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
public class RawSourceDefinitionJson {
   private String rawSourcePreviewerClass = null;
   private String mimeType = null;
   private List<ConfigDefinitionJson> configDefinitions = new ArrayList<ConfigDefinitionJson>();

   @ApiModelProperty("")
   @JsonProperty("rawSourcePreviewerClass")
   public String getRawSourcePreviewerClass() {
      return this.rawSourcePreviewerClass;
   }

   public void setRawSourcePreviewerClass(String rawSourcePreviewerClass) {
      this.rawSourcePreviewerClass = rawSourcePreviewerClass;
   }

   @ApiModelProperty("")
   @JsonProperty("mimeType")
   public String getMimeType() {
      return this.mimeType;
   }

   public void setMimeType(String mimeType) {
      this.mimeType = mimeType;
   }

   @ApiModelProperty("")
   @JsonProperty("configDefinitions")
   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public void setConfigDefinitions(List<ConfigDefinitionJson> configDefinitions) {
      this.configDefinitions = configDefinitions;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class RawSourceDefinitionJson {\n");
      sb.append("    rawSourcePreviewerClass: ").append(StringUtil.toIndentedString(this.rawSourcePreviewerClass)).append("\n");
      sb.append("    mimeType: ").append(StringUtil.toIndentedString(this.mimeType)).append("\n");
      sb.append("    configDefinitions: ").append(StringUtil.toIndentedString(this.configDefinitions)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
