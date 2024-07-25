package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class StageLibraryManifestJson {
   private String manifestType;
   private String manifestVersion;
   private String signatureCrt;
   private String stageLibId;
   private String stageLibFile;
   private String stageLibFileSha1;
   private String stageLibFileSha256;
   private String stageLibLabel;
   private String stageLibVersion;
   private String stageLibLicense;
   private String stageLibMinSdcVersion;
   private List<StageInfoJson> stages;
   private boolean installed;

   @JsonCreator
   public StageLibraryManifestJson(@JsonProperty("manifest.type") String manifestType, @JsonProperty("manifest.version") String manifestVersion, @JsonProperty("signatureCrt") String signatureCrt, @JsonProperty("stagelib.id") String stageLibId, @JsonProperty("stagelib.file") String stageLibFile, @JsonProperty("stagelib.file.sha1") String stageLibFileSha1, @JsonProperty("stagelib.file.sha256") String stageLibFileSha256, @JsonProperty("stagelib.label") String stageLibLabel, @JsonProperty("stagelib.version") String stageLibVersion, @JsonProperty("stagelib.license") String stageLibLicense, @JsonProperty("stagelib.min.sdc.version") String stageLibMinSdcVersion, @JsonProperty("stage-libraries") List<StageInfoJson> stages) {
      this.manifestType = manifestType;
      this.manifestVersion = manifestVersion;
      this.signatureCrt = signatureCrt;
      this.stageLibId = stageLibId;
      this.stageLibFile = stageLibFile;
      this.stageLibFileSha1 = stageLibFileSha1;
      this.stageLibFileSha256 = stageLibFileSha256;
      this.stageLibLabel = stageLibLabel;
      this.stageLibVersion = stageLibVersion;
      this.stageLibLicense = stageLibLicense;
      this.stageLibMinSdcVersion = stageLibMinSdcVersion;
      this.stages = stages;
   }

   public StageLibraryManifestJson(String stageLibId, String stageLibLabel, List<StageInfoJson> stages, boolean installed) {
      this.stageLibId = stageLibId;
      this.stageLibLabel = stageLibLabel;
      this.stages = stages;
      this.installed = installed;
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

   public String getStageLibId() {
      return this.stageLibId;
   }

   public void setStageLibId(String stageLibId) {
      this.stageLibId = stageLibId;
   }

   public String getStageLibFile() {
      return this.stageLibFile;
   }

   public void setStageLibFile(String stageLibFile) {
      this.stageLibFile = stageLibFile;
   }

   public String getStageLibFileSha1() {
      return this.stageLibFileSha1;
   }

   public void setStageLibFileSha1(String stageLibFileSha1) {
      this.stageLibFileSha1 = stageLibFileSha1;
   }

   public String getStageLibFileSha256() {
      return this.stageLibFileSha256;
   }

   public void setStageLibFileSha256(String stageLibFileSha256) {
      this.stageLibFileSha256 = stageLibFileSha256;
   }

   public String getStageLibLabel() {
      return this.stageLibLabel;
   }

   public void setStageLibLabel(String stageLibLabel) {
      this.stageLibLabel = stageLibLabel;
   }

   public String getStageLibVersion() {
      return this.stageLibVersion;
   }

   public void setStageLibVersion(String stageLibVersion) {
      this.stageLibVersion = stageLibVersion;
   }

   public String getStageLibLicense() {
      return this.stageLibLicense;
   }

   public void setStageLibLicense(String stageLibLicense) {
      this.stageLibLicense = stageLibLicense;
   }

   public String getStageLibMinSdcVersion() {
      return this.stageLibMinSdcVersion != null && !this.stageLibMinSdcVersion.equalsIgnoreCase("undefined") && !this.stageLibMinSdcVersion.equalsIgnoreCase("not-specified") ? this.stageLibMinSdcVersion : "";
   }

   public void setStageLibMinSdcVersion(String stageLibMinSdcVersion) {
      this.stageLibMinSdcVersion = stageLibMinSdcVersion == null ? "" : stageLibMinSdcVersion.trim();
   }

   public List<StageInfoJson> getStages() {
      return this.stages;
   }

   public void setStages(List<StageInfoJson> stages) {
      this.stages = stages;
   }

   public boolean isInstalled() {
      return this.installed;
   }

   public void setInstalled(boolean installed) {
      this.installed = installed;
   }
}
