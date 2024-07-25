package com.streamsets.datacollector.client.model;

import java.util.ArrayList;
import java.util.List;

public class ServiceDefinitionJson {
   private String className = null;
   private String version = null;
   private String description = null;
   private String label = null;
   private String library = null;
   private String libraryLabel = null;
   private ConfigGroupDefinitionJson configGroupDefinition = null;
   private Boolean privateClassLoader = null;
   private String provides = null;
   private List<ConfigDefinitionJson> configDefinitions = new ArrayList<>();

   public String getClassName() {
      return this.className;
   }

   public void setClassName(String className) {
      this.className = className;
   }

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public String getLabel() {
      return this.label;
   }

   public void setLabel(String label) {
      this.label = label;
   }

   public String getLibrary() {
      return this.library;
   }

   public void setLibrary(String library) {
      this.library = library;
   }

   public String getLibraryLabel() {
      return this.libraryLabel;
   }

   public void setLibraryLabel(String libraryLabel) {
      this.libraryLabel = libraryLabel;
   }

   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   public void setConfigGroupDefinition(ConfigGroupDefinitionJson configGroupDefinition) {
      this.configGroupDefinition = configGroupDefinition;
   }

   public Boolean getPrivateClassLoader() {
      return this.privateClassLoader;
   }

   public void setPrivateClassLoader(Boolean privateClassLoader) {
      this.privateClassLoader = privateClassLoader;
   }

   public String getProvides() {
      return this.provides;
   }

   public void setProvides(String provides) {
      this.provides = provides;
   }

   public List getConfigDefinitions() {
      return this.configDefinitions;
   }

   public void setConfigDefinitions(List configDefinitions) {
      this.configDefinitions = configDefinitions;
   }
}
