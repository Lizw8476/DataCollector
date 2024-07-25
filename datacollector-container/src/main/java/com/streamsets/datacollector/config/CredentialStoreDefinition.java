package com.streamsets.datacollector.config;

public class CredentialStoreDefinition {
   private final String name;
   private final String label;
   private final String description;
   private final StageLibraryDefinition stageLibraryDefinition;
   private final Class storeClass;

   public CredentialStoreDefinition(StageLibraryDefinition stageLibraryDefinition, Class storeClass, String name, String label, String description) {
      this.stageLibraryDefinition = stageLibraryDefinition;
      this.storeClass = storeClass;
      this.name = name;
      this.label = label;
      this.description = description;
   }

   public String getName() {
      return this.name;
   }

   public String getLabel() {
      return this.label;
   }

   public String getDescription() {
      return this.description;
   }

   public StageLibraryDefinition getStageLibraryDefinition() {
      return this.stageLibraryDefinition;
   }

   public Class getStoreClass() {
      return this.storeClass;
   }
}
