package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.PipelineFragmentDefinition;
import java.util.List;

public class PipelineFragmentDefinitionJson {
   private final PipelineFragmentDefinition pipelineFragmentDefinition;

   PipelineFragmentDefinitionJson(PipelineFragmentDefinition pipelineFragmentDefinition) {
      this.pipelineFragmentDefinition = pipelineFragmentDefinition;
   }

   public List getConfigDefinitions() {
      return BeanHelper.wrapConfigDefinitions(this.pipelineFragmentDefinition.getConfigDefinitions());
   }

   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return BeanHelper.wrapConfigGroupDefinition(this.pipelineFragmentDefinition.getConfigGroupDefinition());
   }
}
