package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.Map;

public class ConfigGroupDefinitionJson {
   private final ConfigGroupDefinition configGroupDefinition;

   public ConfigGroupDefinitionJson(ConfigGroupDefinition configGroupDefinition) {
      Utils.checkNotNull(configGroupDefinition, "configGroupDefinition");
      this.configGroupDefinition = configGroupDefinition;
   }

   public Map getClassNameToGroupsMap() {
      return this.configGroupDefinition.getClassNameToGroupsMap();
   }

   public List getGroupNameToLabelMapList() {
      return this.configGroupDefinition.getGroupNameToLabelMapList();
   }
}
