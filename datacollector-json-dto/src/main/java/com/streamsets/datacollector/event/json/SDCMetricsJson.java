package com.streamsets.datacollector.event.json;

import java.util.Map;

public class SDCMetricsJson {
   private long timestamp;
   private Map metadata;
   private String sdcId;
   private MetricRegistryJson metrics;
   private boolean isAggregated;
   private String masterSdcId;

   public long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = timestamp;
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public void setMetadata(Map metadata) {
      this.metadata = metadata;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public void setSdcId(String sdcId) {
      this.sdcId = sdcId;
   }

   public void setMasterSdcId(String masterSdcId) {
      this.masterSdcId = masterSdcId;
   }

   public String getMasterSdcId() {
      return this.masterSdcId;
   }

   public MetricRegistryJson getMetrics() {
      return this.metrics;
   }

   public void setMetrics(MetricRegistryJson metrics) {
      this.metrics = metrics;
   }

   public boolean isAggregated() {
      return this.isAggregated;
   }

   public void setAggregated(boolean aggregated) {
      this.isAggregated = aggregated;
   }
}
