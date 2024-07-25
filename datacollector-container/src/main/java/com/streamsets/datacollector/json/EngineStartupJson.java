package com.streamsets.datacollector.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class EngineStartupJson {
   private String version;
   private String buildTime;
   private String javaVersion;
   private String url;
   private EngineHeartbeatJson initialHeartbeat;

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public String getBuildTime() {
      return this.buildTime;
   }

   public void setBuildTime(String buildTime) {
      this.buildTime = buildTime;
   }

   public String getJavaVersion() {
      return this.javaVersion;
   }

   public void setJavaVersion(String javaVersion) {
      this.javaVersion = javaVersion;
   }

   public String getUrl() {
      return this.url;
   }

   public void setUrl(String url) {
      this.url = url;
   }

   public EngineHeartbeatJson getInitialHeartbeat() {
      return this.initialHeartbeat;
   }

   public void setInitialHeartbeat(EngineHeartbeatJson initialHeartbeat) {
      this.initialHeartbeat = initialHeartbeat;
   }
}
