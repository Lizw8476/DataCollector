package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ExplorerDefinition;

public class ExplorerDefinitionJson {
   private final ExplorerDefinition explorerDefinition;

   public ExplorerDefinitionJson(ExplorerDefinition explorerDefinition) {
      this.explorerDefinition = explorerDefinition;
   }

   public String getType() {
      return this.explorerDefinition.getType();
   }

   public ExplorerSchemaJson getExplorerSchemaJson() {
      return new ExplorerSchemaJson(this.explorerDefinition.getExplorerSchema());
   }
}
