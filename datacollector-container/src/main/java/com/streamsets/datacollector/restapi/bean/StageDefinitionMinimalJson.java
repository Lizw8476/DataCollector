package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class StageDefinitionMinimalJson {
   private String name;
   private String version;
   private String library;
   private String libraryLabel;

   public StageDefinitionMinimalJson(String name, String version, String library, String libraryLabel) {
      this.name = name;
      this.version = version;
      this.library = library;
      this.libraryLabel = libraryLabel;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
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
}
