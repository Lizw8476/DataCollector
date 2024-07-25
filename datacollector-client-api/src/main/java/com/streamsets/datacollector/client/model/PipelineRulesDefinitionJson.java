package com.streamsets.datacollector.client.model;

import java.util.ArrayList;
import java.util.List;

public class PipelineRulesDefinitionJson {
   private ConfigGroupDefinitionJson configGroupDefinition = null;
   private List<ConfigDefinitionJson> configDefinitions = new ArrayList<ConfigDefinitionJson>();

   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   public void setConfigGroupDefinition(ConfigGroupDefinitionJson configGroupDefinition) {
      this.configGroupDefinition = configGroupDefinition;
   }

   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public void setConfigDefinitions(List<ConfigDefinitionJson> configDefinitions) {
      this.configDefinitions = configDefinitions;
   }
}
