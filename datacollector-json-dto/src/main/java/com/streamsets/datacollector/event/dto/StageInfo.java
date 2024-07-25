package com.streamsets.datacollector.event.dto;

public class StageInfo {
   private String stageName;
   private int stageVersion;
   private String libraryName;

   public StageInfo() {
   }

   public StageInfo(String stageName, int stageVersion, String libraryName) {
      this.stageName = stageName;
      this.stageVersion = stageVersion;
      this.libraryName = libraryName;
   }

   public String getStageName() {
      return this.stageName;
   }

   public void setStageName(String stageName) {
      this.stageName = stageName;
   }

   public int getStageVersion() {
      return this.stageVersion;
   }

   public void setStageVersion(int stageVersion) {
      this.stageVersion = stageVersion;
   }

   public String getLibraryName() {
      return this.libraryName;
   }

   public void setLibraryName(String libraryName) {
      this.libraryName = libraryName;
   }
}
