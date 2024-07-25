package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class StageLibraryExtrasJson {
   private String id;
   private String libraryId;
   private String fileName;

   @JsonCreator
   public StageLibraryExtrasJson(@JsonProperty("id") String id, @JsonProperty("libraryId") String libraryId, @JsonProperty("fileName") String fileName) {
      this.id = id;
      this.libraryId = libraryId;
      this.fileName = fileName;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getLibraryId() {
      return this.libraryId;
   }

   public void setLibraryId(String libraryId) {
      this.libraryId = libraryId;
   }

   public String getFileName() {
      return this.fileName;
   }

   public void setFileName(String fileName) {
      this.fileName = fileName;
   }
}
