package com.streamsets.datacollector.event.json;

import java.util.List;

public class SDCInfoEventJson implements EventJson {
   private String sdcId;
   private String httpUrl;
   private String javaVersion;
   private List<StageInfoJson> stageInfoList;
   private SDCBuildInfoJson sdcBuildInfo;
   private List<String> labels;
   private boolean edge = false;
   private int offsetProtocolVersion = 1;
   private String deploymentId;
   private String cspDeploymentId;
   private long totalMemory;

   public String getSdcId() {
      return this.sdcId;
   }

   public void setSdcId(String sdcId) {
      this.sdcId = sdcId;
   }

   public String getHttpUrl() {
      return this.httpUrl;
   }

   public void setHttpUrl(String httpUrl) {
      this.httpUrl = httpUrl;
   }

   public String getJavaVersion() {
      return this.javaVersion;
   }

   public void setJavaVersion(String javaVersion) {
      this.javaVersion = javaVersion;
   }

   public List<StageInfoJson> getStageDefinitionList() {
      return this.stageInfoList;
   }

   public void setStageDefinitionList(List<StageInfoJson> stageDefinitionList) {
      this.stageInfoList = stageDefinitionList;
   }

   public SDCBuildInfoJson getSdcBuildInfo() {
      return this.sdcBuildInfo;
   }

   public void setSdcBuildInfo(SDCBuildInfoJson sdcBuildInfo) {
      this.sdcBuildInfo = sdcBuildInfo;
   }

   public List<StageInfoJson> getStageInfoList() {
      return this.stageInfoList;
   }

   public void setStageInfoList(List<StageInfoJson> stageInfoList) {
      this.stageInfoList = stageInfoList;
   }

   public List<String> getLabels() {
      return this.labels;
   }

   public void setLabels(List<String> labels) {
      this.labels = labels;
   }

   public boolean isEdge() {
      return this.edge;
   }

   public void setEdge(boolean edge) {
      this.edge = edge;
   }

   public int getOffsetProtocolVersion() {
      return this.offsetProtocolVersion;
   }

   public void setOffsetProtocolVersion(int offsetProtocolVersion) {
      this.offsetProtocolVersion = offsetProtocolVersion;
   }

   public String getDeploymentId() {
      return this.deploymentId;
   }

   public void setDeploymentId(String deploymentId) {
      this.deploymentId = deploymentId;
   }

   public String getCspDeploymentId() {
      return this.cspDeploymentId;
   }

   public void setCspDeploymentId(String cspDeploymentId) {
      this.cspDeploymentId = cspDeploymentId;
   }

   public long getTotalMemory() {
      return this.totalMemory;
   }

   public void setTotalMemory(long totalMemory) {
      this.totalMemory = totalMemory;
   }
}
