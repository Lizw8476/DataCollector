package com.streamsets.datacollector.usagestats;

import com.google.common.base.Preconditions;
import java.util.Map;

public abstract class SystemStats {
   public static final String VERSION = "1.4";
   private String version = "1.4";
   private String sdcId;
   private String productName;
   private String dataCollectorVersion = "";
   private String buildRepoSha;
   private Map<String, Object> extraInfo;
   private boolean dpmEnabled;
   private boolean staticWebDisabled;
   private ActivationInfo activationInfo;

   public String getVersion() {
      return this.version;
   }

   public SystemStats setVersion(String version) {
      this.version = version;
      return this;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public SystemStats setSdcId(String sdcId) {
      this.sdcId = sdcId;
      return this;
   }

   public String getProductName() {
      return this.productName;
   }

   public SystemStats setProductName(String productName) {
      this.productName = productName;
      return this;
   }

   public String getDataCollectorVersion() {
      return this.dataCollectorVersion;
   }

   public SystemStats setDataCollectorVersion(String dataCollectorVersion) {
      this.dataCollectorVersion = dataCollectorVersion;
      return this;
   }

   public String getBuildRepoSha() {
      return this.buildRepoSha;
   }

   public SystemStats setBuildRepoSha(String buildRepoSha) {
      this.buildRepoSha = buildRepoSha;
      return this;
   }

   public Map<String, Object> getExtraInfo() {
      return this.extraInfo;
   }

   public SystemStats setExtraInfo(Map<String, Object> extraInfo) {
      this.extraInfo = extraInfo;
      return this;
   }

   public boolean isDpmEnabled() {
      return this.dpmEnabled;
   }

   public SystemStats setDpmEnabled(boolean dpmEnabled) {
      this.dpmEnabled = dpmEnabled;
      return this;
   }

   public boolean isStaticWebDisabled() {
      return this.staticWebDisabled;
   }

   public SystemStats setStaticWebDisabled(boolean staticWebDisabled) {
      this.staticWebDisabled = staticWebDisabled;
      return this;
   }

   public ActivationInfo getActivationInfo() {
      return this.activationInfo;
   }

   public SystemStats setActivationInfo(ActivationInfo activationInfo) {
      this.activationInfo = activationInfo;
      return this;
   }

   public SystemStats copyFrom(SystemStats sysStats) {
      Preconditions.checkNotNull(sysStats, "sysStats");
      return this.setVersion(sysStats.getVersion()).setSdcId(sysStats.getSdcId()).setProductName(sysStats.getProductName()).setDataCollectorVersion(sysStats.getDataCollectorVersion()).setBuildRepoSha(sysStats.getBuildRepoSha()).setExtraInfo(sysStats.getExtraInfo()).setDpmEnabled(sysStats.isDpmEnabled()).setStaticWebDisabled(sysStats.isStaticWebDisabled()).setActivationInfo(sysStats.getActivationInfo());
   }
}
