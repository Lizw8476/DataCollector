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
public class PipelineDefinitionJson {
   private ConfigGroupDefinitionJson configGroupDefinition = null;
   private List<ConfigDefinitionJson> configDefinitions = new ArrayList();
   private List<CompositeConfigDefinitionJson> compositeConfigDefinitions = new ArrayList();
   private List<ExplorerDefinitionJson> explorerDefinitions = new ArrayList();
   private ExplorerSchemaJson explorerSchema;

   @ApiModelProperty("")
   @JsonProperty("configGroupDefinition")
   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   public void setConfigGroupDefinition(ConfigGroupDefinitionJson configGroupDefinition) {
      this.configGroupDefinition = configGroupDefinition;
   }

   @ApiModelProperty("")
   @JsonProperty("configDefinitions")
   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public void setConfigDefinitions(List<ConfigDefinitionJson> configDefinitions) {
      this.configDefinitions = configDefinitions;
   }

   @ApiModelProperty("")
   @JsonProperty("compositeConfigDefinitions")
   public List<CompositeConfigDefinitionJson> getCompositeConfigDefinitions() {
      return this.compositeConfigDefinitions;
   }

   public PipelineDefinitionJson setCompositeConfigDefinitions(List<CompositeConfigDefinitionJson> compositeConfigDefinitions) {
      this.compositeConfigDefinitions = compositeConfigDefinitions;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("explorerSchema")
   public ExplorerSchemaJson getExplorerSchema() {
      return this.explorerSchema;
   }

   public PipelineDefinitionJson setExplorerSchema(ExplorerSchemaJson explorerSchema) {
      this.explorerSchema = explorerSchema;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("explorerDefinitions")
   public List<ExplorerDefinitionJson> getExplorerDefinitions() {
      return this.explorerDefinitions;
   }

   public PipelineDefinitionJson setExplorerDefinitions(List<ExplorerDefinitionJson> explorerDefinitions) {
      this.explorerDefinitions = explorerDefinitions;
      return this;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class PipelineDefinitionJson {\n");
      sb.append("    configGroupDefinition: ").append(StringUtil.toIndentedString(this.configGroupDefinition)).append("\n");
      sb.append("    configDefinitions: ").append(StringUtil.toIndentedString(this.configDefinitions)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
