package com.streamsets.datacollector.event.dto;

import java.util.List;
import java.util.function.Function;

public class PipelinePreviewEvent extends PipelineStartEvent {
   private int batches;
   private int batchSize;
   private boolean skipTargets;
   private boolean skipLifecycleEvents;
   private String stopStage;
   private String stageOutputsToOverrideJsonText;
   private long timeoutMillis;
   private boolean testOrigin;
   private Function afterActionsFunction;

   public PipelinePreviewEvent() {
   }

   public PipelinePreviewEvent(String name, String rev, String user, List interceptorConfiguration, int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, long timeoutMillis, boolean testOrigin, String stageOutputsToOverrideJsonText, List groups, boolean enableSnowparkDebugging) {
      super(name, rev, user, null, null, null, null, null, null, interceptorConfiguration, groups, false, enableSnowparkDebugging);
      this.batches = batches;
      this.batchSize = batchSize;
      this.skipTargets = skipTargets;
      this.skipLifecycleEvents = skipLifecycleEvents;
      this.stopStage = stopStage;
      this.timeoutMillis = timeoutMillis;
      this.testOrigin = testOrigin;
      this.stageOutputsToOverrideJsonText = stageOutputsToOverrideJsonText;
   }

   public int getBatches() {
      return this.batches;
   }

   public void setBatches(int batches) {
      this.batches = batches;
   }

   public int getBatchSize() {
      return this.batchSize;
   }

   public void setBatchSize(int batchSize) {
      this.batchSize = batchSize;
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

   public String getStopStage() {
      return this.stopStage;
   }

   public void setStopStage(String stopStage) {
      this.stopStage = stopStage;
   }

   public long getTimeoutMillis() {
      return this.timeoutMillis;
   }

   public void setTimeoutMillis(long timeoutMillis) {
      this.timeoutMillis = timeoutMillis;
   }

   public boolean isTestOrigin() {
      return this.testOrigin;
   }

   public void setTestOrigin(boolean testOrigin) {
      this.testOrigin = testOrigin;
   }

   public Function getAfterActionsFunction() {
      return this.afterActionsFunction;
   }

   public void setAfterActionsFunction(Function afterActionsFunction) {
      this.afterActionsFunction = afterActionsFunction;
   }

   public String getStageOutputsToOverrideJsonText() {
      return this.stageOutputsToOverrideJsonText;
   }

   public void setStageOutputsToOverrideJsonText(String stageOutputsToOverrideJsonText) {
      this.stageOutputsToOverrideJsonText = stageOutputsToOverrideJsonText;
   }
}
