package com.streamsets.datacollector.event.json;

public class StageInfoJson {
   private String stageName;
   private int stageVersion;
   private String libraryName;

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
