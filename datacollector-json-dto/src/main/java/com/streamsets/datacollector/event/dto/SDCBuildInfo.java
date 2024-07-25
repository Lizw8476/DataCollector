package com.streamsets.datacollector.event.dto;

public class SDCBuildInfo {
   private String version;
   private String builtDate;
   private String builtBy;
   private String builtRepoSha;
   private String sourceMd5Checksum;

   public SDCBuildInfo() {
   }

   public SDCBuildInfo(String version, String builtDate, String builtBy, String builtRepoSha, String sourceMd5Checksum) {
      this.version = version;
      this.builtDate = builtDate;
      this.builtBy = builtBy;
      this.builtRepoSha = builtRepoSha;
      this.sourceMd5Checksum = sourceMd5Checksum;
   }

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public String getBuiltDate() {
      return this.builtDate;
   }

   public void setBuiltDate(String builtDate) {
      this.builtDate = builtDate;
   }

   public String getBuiltBy() {
      return this.builtBy;
   }

   public void setBuiltBy(String builtBy) {
      this.builtBy = builtBy;
   }

   public String getBuiltRepoSha() {
      return this.builtRepoSha;
   }

   public void setBuiltRepoSha(String builtRepoSha) {
      this.builtRepoSha = builtRepoSha;
   }

   public String getSourceMd5Checksum() {
      return this.sourceMd5Checksum;
   }

   public void setSourceMd5Checksum(String sourceMd5Checksum) {
      this.sourceMd5Checksum = sourceMd5Checksum;
   }
}
