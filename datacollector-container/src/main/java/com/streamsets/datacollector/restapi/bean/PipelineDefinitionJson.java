package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import java.util.List;
import java.util.stream.Collectors;

public class PipelineDefinitionJson {
   private final PipelineDefinition pipelineDefinition;

   PipelineDefinitionJson(PipelineDefinition pipelineDefinition) {
      this.pipelineDefinition = pipelineDefinition;
   }

   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return BeanHelper.wrapConfigDefinitions(this.pipelineDefinition.getConfigDefinitions());
   }

   public List<CompositeConfigDefinitionJson> getCompositeConfigDefinitions() {
      return BeanHelper.wrapCompositeConfigDefinitions(this.pipelineDefinition.getCompositeConfigDefinitions());
   }

   public ExplorerSchemaJson getExplorerSchema() {
      return this.pipelineDefinition.getExplorerSchema() instanceof ExplorerSchema.None ? null : new ExplorerSchemaJson(this.pipelineDefinition.getExplorerSchema());
   }

   public List<ExplorerDefinitionJson> getExplorerDefinitions() {
      return this.pipelineDefinition.getExplorerDefinitions() == null ? null : this.pipelineDefinition.getExplorerDefinitions().stream().map(ExplorerDefinitionJson::new).collect(Collectors.toList());
   }

   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return BeanHelper.wrapConfigGroupDefinition(this.pipelineDefinition.getConfigGroupDefinition());
   }
}
