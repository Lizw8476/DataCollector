package com.streamsets.datacollector.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class EngineHeartbeatResponseJson {
   private long heatbeatFrequency;
   private long lastRestartRequested;
   private long lastShutdownRequested;

   public long getHeatbeatFrequency() {
      return this.heatbeatFrequency;
   }

   public void setHeatbeatFrequency(long heatbeatFrequency) {
      this.heatbeatFrequency = heatbeatFrequency;
   }

   public long getLastRestartRequested() {
      return this.lastRestartRequested;
   }

   public void setLastRestartRequested(long lastRestartRequested) {
      this.lastRestartRequested = lastRestartRequested;
   }

   public long getLastShutdownRequested() {
      return this.lastShutdownRequested;
   }

   public void setLastShutdownRequested(long lastShutdownRequested) {
      this.lastShutdownRequested = lastShutdownRequested;
   }
}
