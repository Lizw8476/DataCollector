package com.streamsets.datacollector.metering;

import java.util.Map;

public class MeteringData {
   private String id;
   private String pipelineId;
   private String jobId;
   private String runId;
   private String jobActiveEngineId;
   private Long startTime;
   private Long endTime;
   private String userId;
   private String environmentId;
   private String deploymentId;
   private Map metrics;

   public String getId() {
      return this.id;
   }

   public MeteringData setId(String id) {
      this.id = id;
      return this;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public MeteringData setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
      return this;
   }

   public String getJobId() {
      return this.jobId;
   }

   public MeteringData setJobId(String jobId) {
      this.jobId = jobId;
      return this;
   }

   public String getRunId() {
      return this.runId;
   }

   public MeteringData setRunId(String runId) {
      this.runId = runId;
      return this;
   }

   public String getJobActiveEngineId() {
      return this.jobActiveEngineId;
   }

   public MeteringData setJobActiveEngineId(String jobActiveEngineId) {
      this.jobActiveEngineId = jobActiveEngineId;
      return this;
   }

   public Long getStartTime() {
      return this.startTime;
   }

   public MeteringData setStartTime(Long startTime) {
      this.startTime = startTime;
      return this;
   }

   public Long getEndTime() {
      return this.endTime;
   }

   public MeteringData setEndTime(Long endTime) {
      this.endTime = endTime;
      return this;
   }

   public String getUserId() {
      return this.userId;
   }

   public MeteringData setUserId(String userId) {
      this.userId = userId;
      return this;
   }

   public String getEnvironmentId() {
      return this.environmentId;
   }

   public MeteringData setEnvironmentId(String environmentId) {
      this.environmentId = environmentId;
      return this;
   }

   public String getDeploymentId() {
      return this.deploymentId;
   }

   public MeteringData setDeploymentId(String deploymentId) {
      this.deploymentId = deploymentId;
      return this;
   }

   public Map getMetrics() {
      return this.metrics;
   }

   public MeteringData setMetrics(Map metrics) {
      this.metrics = metrics;
      return this;
   }
}
