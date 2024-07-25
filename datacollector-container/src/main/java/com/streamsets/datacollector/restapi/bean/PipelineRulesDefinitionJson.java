package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.PipelineRulesDefinition;
import java.util.List;

public class PipelineRulesDefinitionJson {
   private final PipelineRulesDefinition pipelineRulesDefinition;

   PipelineRulesDefinitionJson(PipelineRulesDefinition pipelineRulesDefinition) {
      this.pipelineRulesDefinition = pipelineRulesDefinition;
   }

   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return BeanHelper.wrapConfigDefinitions(this.pipelineRulesDefinition.getConfigDefinitions());
   }

   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return BeanHelper.wrapConfigGroupDefinition(this.pipelineRulesDefinition.getConfigGroupDefinition());
   }
}
