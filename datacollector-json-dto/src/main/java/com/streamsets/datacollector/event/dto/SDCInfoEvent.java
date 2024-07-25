package com.streamsets.datacollector.event.dto;

import java.util.List;

public class SDCInfoEvent implements Event {
   private String sdcId;
   private String httpUrl;
   private String javaVersion;
   private List<StageInfo> stageInfoList;
   private SDCBuildInfo sdcBuildInfo;
   private List<String> labels;
   private boolean edge = false;
   private int offsetProtocolVersion;
   private String deploymentId;
   private String cspDeploymentId;
   private long totalMemory;

   public SDCInfoEvent() {
   }

   public SDCInfoEvent(String id, String httpUrl, String javaVersion, List<StageInfo> stageInfoList, SDCBuildInfo sdcBuildInfo, List<String> labels, int offsetProtocolVersion, String deploymentId, String cspDeploymentId, long totalMemory) {
      this.sdcId = id;
      this.httpUrl = httpUrl;
      this.javaVersion = javaVersion;
      this.stageInfoList = stageInfoList;
      this.sdcBuildInfo = sdcBuildInfo;
      this.labels = labels;
      this.offsetProtocolVersion = offsetProtocolVersion;
      this.deploymentId = deploymentId;
      this.cspDeploymentId = cspDeploymentId;
      this.totalMemory = totalMemory;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public void setSdcId(String id) {
      this.sdcId = id;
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

   public List<StageInfo> getStageDefinitionList() {
      return this.stageInfoList;
   }

   public void setStageDefinitionList(List<StageInfo> stageDefinitionList) {
      this.stageInfoList = stageDefinitionList;
   }

   public SDCBuildInfo getSdcBuildInfo() {
      return this.sdcBuildInfo;
   }

   public void setSdcBuildInfo(SDCBuildInfo sdcBuildInfo) {
      this.sdcBuildInfo = sdcBuildInfo;
   }

   public List<StageInfo> getStageInfoList() {
      return this.stageInfoList;
   }

   public void setStageInfoList(List<StageInfo> stageInfoList) {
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
