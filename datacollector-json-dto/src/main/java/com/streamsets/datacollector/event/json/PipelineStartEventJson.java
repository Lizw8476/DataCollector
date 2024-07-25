package com.streamsets.datacollector.event.json;

import java.util.List;
import java.util.Map;

public class PipelineStartEventJson extends PipelineBaseEventJson {
   private String email;
   private String jobId;
   private String jobActiveId;
   private String meteringHashId;
   private String meteringHash;
   private String runId;
   private List<InterceptorConfigurationJson> interceptorConfiguration;
   List<String>  groups;
   private boolean startAndCaptureSnapshot;
   private boolean enableSnowparkDebugging;

   public String getEmail() {
      return this.email;
   }

   public void setEmail(String email) {
      this.email = email;
   }

   public String getJobId() {
      return this.jobId;
   }

   public void setJobId(String jobId) {
      this.jobId = jobId;
   }

   public String getJobActiveId() {
      return this.jobActiveId;
   }

   public void setJobActiveId(String jobActiveId) {
      this.jobActiveId = jobActiveId;
   }

   public String getMeteringHashId() {
      return this.meteringHashId;
   }

   public void setMeteringHashId(String meteringHashId) {
      this.meteringHashId = meteringHashId;
   }

   public String getMeteringHash() {
      return this.meteringHash;
   }

   public void setMeteringHash(String meteringHash) {
      this.meteringHash = meteringHash;
   }

   public String getRunId() {
      return this.runId;
   }

   public void setRunId(String runId) {
      this.runId = runId;
   }

   public List<String> getGroups() {
      return this.groups;
   }

   public void setGroups(List<String>  groups) {
      this.groups = groups;
   }

   public List<InterceptorConfigurationJson> getInterceptorConfiguration() {
      return this.interceptorConfiguration;
   }

   public void setInterceptorConfiguration(List<InterceptorConfigurationJson> interceptorConfiguration) {
      this.interceptorConfiguration = interceptorConfiguration;
   }

   public boolean isStartAndCaptureSnapshot() {
      return this.startAndCaptureSnapshot;
   }

   public void setStartAndCaptureSnapshot(boolean startAndCaptureSnapshot) {
      this.startAndCaptureSnapshot = startAndCaptureSnapshot;
   }

   public boolean isEnableSnowparkDebugging() {
      return this.enableSnowparkDebugging;
   }

   public void setEnableSnowparkDebugging(boolean enableSnowparkDebugging) {
      this.enableSnowparkDebugging = enableSnowparkDebugging;
   }

   public static class InterceptorConfigurationJson {
      String stageLibrary;
      String interceptorClassName;
      Map<String, String> parameters;

      public String getStageLibrary() {
         return this.stageLibrary;
      }

      public void setStageLibrary(String stageLibrary) {
         this.stageLibrary = stageLibrary;
      }

      public String getInterceptorClassName() {
         return this.interceptorClassName;
      }

      public void setInterceptorClassName(String interceptorClassName) {
         this.interceptorClassName = interceptorClassName;
      }

      public Map<String, String> getParameters() {
         return this.parameters;
      }

      public void setParameters(Map<String, String> parameters) {
         this.parameters = parameters;
      }
   }
}
