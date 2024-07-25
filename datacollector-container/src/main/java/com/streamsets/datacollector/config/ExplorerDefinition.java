package com.streamsets.datacollector.config;

import com.streamsets.systemexplorer.api.ExplorerSchema;

public class ExplorerDefinition {
   private final String type;
   private final ExplorerSchema explorerSchema;
   private final Class explorerLoader;
   private final Class explorerSearcher;

   public ExplorerDefinition(String type, ExplorerSchema explorerSchema, Class explorerLoader, Class explorerSearcher) {
      this.type = type;
      this.explorerSchema = explorerSchema;
      this.explorerLoader = explorerLoader;
      this.explorerSearcher = explorerSearcher;
   }

   public String getType() {
      return this.type;
   }

   public ExplorerSchema getExplorerSchema() {
      return this.explorerSchema;
   }

   public Class getExplorerLoader() {
      return this.explorerLoader;
   }

   public Class getExplorerSearcher() {
      return this.explorerSearcher;
   }
}
