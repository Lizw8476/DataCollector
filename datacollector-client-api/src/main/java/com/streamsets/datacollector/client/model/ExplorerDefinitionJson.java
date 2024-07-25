package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class ExplorerDefinitionJson {
   private String type = null;
   private ExplorerSchemaJson explorerSchemaJson = null;

   @ApiModelProperty("")
   @JsonProperty("type")
   public String getType() {
      return this.type;
   }

   public ExplorerDefinitionJson setType(String type) {
      this.type = type;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("explorerSchemaJson")
   public ExplorerSchemaJson getExplorerSchemaJson() {
      return this.explorerSchemaJson;
   }

   public ExplorerDefinitionJson setExplorerSchemaJson(ExplorerSchemaJson explorerSchemaJson) {
      this.explorerSchemaJson = explorerSchemaJson;
      return this;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ExplorerDefinitionJson {\n");
      sb.append("    type: ").append(StringUtil.toIndentedString(this.type)).append("\n");
      sb.append("    explorerSchemaJson: ").append(StringUtil.toIndentedString(this.explorerSchemaJson)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
