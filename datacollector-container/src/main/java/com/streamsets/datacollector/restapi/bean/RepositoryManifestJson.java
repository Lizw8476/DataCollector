package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class RepositoryManifestJson {
   private String manifestType;
   private String manifestVersion;
   private String signatureCrt;
   private String repoLabel;
   private String stageLibrariesVersion;
   private String stageLibrariesLicense;
   private String stageLibrariesMinSdcVersion;
   private List<StageLibrariesJson> stageLibraries;
   private String repoUrl;

   public RepositoryManifestJson() {
   }

   @JsonCreator
   public RepositoryManifestJson(@JsonProperty("manifest.type") String manifestType, @JsonProperty("manifest.version") String manifestVersion, @JsonProperty("signatureCrt") String signatureCrt, @JsonProperty("repo.label") String repoLabel, @JsonProperty("stage-libraries.version") String stageLibrariesVersion, @JsonProperty("stage-libraries.license") String stageLibrariesLicense, @JsonProperty("stage-libraries.min.sdc.version") String stageLibrariesMinSdcVersion, @JsonProperty("stage-libraries") List<StageLibrariesJson> stageLibraries) {
      this.manifestType = manifestType;
      this.manifestVersion = manifestVersion;
      this.signatureCrt = signatureCrt;
      this.repoLabel = repoLabel;
      this.stageLibrariesVersion = stageLibrariesVersion;
      this.stageLibrariesLicense = stageLibrariesLicense;
      this.stageLibrariesMinSdcVersion = stageLibrariesMinSdcVersion;
      this.stageLibraries = stageLibraries;
   }

   public String getManifestType() {
      return this.manifestType;
   }

   public void setManifestType(String manifestType) {
      this.manifestType = manifestType;
   }

   public String getManifestVersion() {
      return this.manifestVersion;
   }

   public void setManifestVersion(String manifestVersion) {
      this.manifestVersion = manifestVersion;
   }

   public String getSignatureCrt() {
      return this.signatureCrt;
   }

   public void setSignatureCrt(String signatureCrt) {
      this.signatureCrt = signatureCrt;
   }

   public String getRepoLabel() {
      return this.repoLabel;
   }

   public void setRepoLabel(String repoLabel) {
      this.repoLabel = repoLabel;
   }

   public String getStageLibrariesVersion() {
      return this.stageLibrariesVersion;
   }

   public void setStageLibrariesVersion(String stageLibrariesVersion) {
      this.stageLibrariesVersion = stageLibrariesVersion;
   }

   public String getStageLibrariesLicense() {
      return this.stageLibrariesLicense;
   }

   public void setStageLibrariesLicense(String stageLibrariesLicense) {
      this.stageLibrariesLicense = stageLibrariesLicense;
   }

   public String getStageLibrariesMinSdcVersion() {
      return this.stageLibrariesMinSdcVersion != null && !this.stageLibrariesMinSdcVersion.equalsIgnoreCase("undefined") && !this.stageLibrariesMinSdcVersion.equalsIgnoreCase("not-specified") ? this.stageLibrariesMinSdcVersion : "";
   }

   public void setStageLibrariesMinSdcVersion(String stageLibrariesMinSdcVersion) {
      this.stageLibrariesMinSdcVersion = stageLibrariesMinSdcVersion == null ? "" : stageLibrariesMinSdcVersion.trim();
   }

   public List<StageLibrariesJson> getStageLibraries() {
      return this.stageLibraries;
   }

   public void setStageLibraries(List<StageLibrariesJson> stageLibraries) {
      this.stageLibraries = stageLibraries;
   }

   public String getRepoUrl() {
      return this.repoUrl;
   }

   public void setRepoUrl(String repoUrl) {
      this.repoUrl = repoUrl;
   }
}
