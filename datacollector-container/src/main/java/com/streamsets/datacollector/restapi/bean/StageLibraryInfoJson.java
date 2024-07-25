package com.streamsets.datacollector.restapi.bean;

public class StageLibraryInfoJson {
   private String libraryId;
   private String libraryLabel;
   private String libraryVersion;

   public StageLibraryInfoJson(String libraryId, String libraryLabel, String libraryVersion) {
      this.libraryId = libraryId;
      this.libraryLabel = libraryLabel;
      this.libraryVersion = libraryVersion;
   }

   public String getLibraryId() {
      return this.libraryId;
   }

   public void setLibraryId(String libraryId) {
      this.libraryId = libraryId;
   }

   public String getLibraryLabel() {
      return this.libraryLabel;
   }

   public void setLibraryLabel(String libraryLabel) {
      this.libraryLabel = libraryLabel;
   }

   public String getLibraryVersion() {
      return this.libraryVersion;
   }

   public void setLibraryVersion(String libraryLabel) {
      this.libraryVersion = libraryLabel;
   }
}
