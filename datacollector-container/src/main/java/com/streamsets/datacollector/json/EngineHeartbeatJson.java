package com.streamsets.datacollector.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class EngineHeartbeatJson {
   private EngineStatus engineStatus;
   private String engineStatusDetailMessage;
   private double cpuLoad;
   private long memoryUsed;
   private long memoryTotal;
   private long pipelineCount;

   public EngineStatus getEngineStatus() {
      return this.engineStatus;
   }

   public void setEngineStatus(EngineStatus engineStatus) {
      this.engineStatus = engineStatus;
   }

   public String getEngineStatusDetailMessage() {
      return this.engineStatusDetailMessage;
   }

   public void setEngineStatusDetailMessage(String engineStatusDetailMessage) {
      this.engineStatusDetailMessage = engineStatusDetailMessage;
   }

   public double getCpuLoad() {
      return this.cpuLoad;
   }

   public void setCpuLoad(double cpuLoad) {
      this.cpuLoad = cpuLoad;
   }

   public long getMemoryUsed() {
      return this.memoryUsed;
   }

   public void setMemoryUsed(long memoryUsed) {
      this.memoryUsed = memoryUsed;
   }

   public long getMemoryTotal() {
      return this.memoryTotal;
   }

   public void setMemoryTotal(long memoryTotal) {
      this.memoryTotal = memoryTotal;
   }

   public long getPipelineCount() {
      return this.pipelineCount;
   }

   public void setPipelineCount(long pipelineCount) {
      this.pipelineCount = pipelineCount;
   }
}
