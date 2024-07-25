package com.streamsets.datacollector.dynamicpreview;

import java.util.HashMap;
import java.util.Map;

public class DynamicPreviewRequestJson {
   private DynamicPreviewType type;
   private Map parameters = new HashMap();
   private int batchSize;
   private int batches;
   private boolean skipTargets;
   private boolean skipLifecycleEvents;
   private String endStageInstanceName;
   private long timeout;
   private boolean testOrigin;
   private String stageOutputsToOverrideJsonText;

   public DynamicPreviewType getType() {
      return this.type;
   }

   public void setType(DynamicPreviewType type) {
      this.type = type;
   }

   public Map getParameters() {
      return this.parameters;
   }

   public void setParameters(Map parameters) {
      this.parameters = parameters;
   }

   public int getBatchSize() {
      return this.batchSize;
   }

   public void setBatchSize(int batchSize) {
      this.batchSize = batchSize;
   }

   public int getBatches() {
      return this.batches;
   }

   public void setBatches(int batches) {
      this.batches = batches;
   }

   public boolean isSkipTargets() {
      return this.skipTargets;
   }

   public void setSkipTargets(boolean skipTargets) {
      this.skipTargets = skipTargets;
   }

   public boolean isSkipLifecycleEvents() {
      return this.skipLifecycleEvents;
   }

   public void setSkipLifecycleEvents(boolean skipLifecycleEvents) {
      this.skipLifecycleEvents = skipLifecycleEvents;
   }

   public String getEndStageInstanceName() {
      return this.endStageInstanceName;
   }

   public void setEndStageInstanceName(String endStageInstanceName) {
      this.endStageInstanceName = endStageInstanceName;
   }

   public long getTimeout() {
      return this.timeout;
   }

   public void setTimeout(long timeout) {
      this.timeout = timeout;
   }

   public boolean isTestOrigin() {
      return this.testOrigin;
   }

   public void setTestOrigin(boolean testOrigin) {
      this.testOrigin = testOrigin;
   }

   public String getStageOutputsToOverrideJsonText() {
      return this.stageOutputsToOverrideJsonText;
   }

   public void setStageOutputsToOverrideJsonText(String stageOutputsToOverrideJsonText) {
      this.stageOutputsToOverrideJsonText = stageOutputsToOverrideJsonText;
   }
}
