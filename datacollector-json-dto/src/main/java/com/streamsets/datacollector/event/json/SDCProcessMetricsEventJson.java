package com.streamsets.datacollector.event.json;

public class SDCProcessMetricsEventJson implements EventJson {
   private long timestamp;
   private String sdcId;
   private double cpuLoad;
   private double usedMemory;

   public long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = timestamp;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public void setSdcId(String sdcId) {
      this.sdcId = sdcId;
   }

   public double getCpuLoad() {
      return this.cpuLoad;
   }

   public void setCpuLoad(double cpuLoad) {
      this.cpuLoad = cpuLoad;
   }

   public double getUsedMemory() {
      return this.usedMemory;
   }

   public void setUsedMemory(double usedMemory) {
      this.usedMemory = usedMemory;
   }
}
