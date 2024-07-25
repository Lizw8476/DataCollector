package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeInfo.Id;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.runner.Pipeline;

@JsonTypeInfo(
   use = Id.CLASS,
   property = "class"
)
public abstract class AbstractStatsExtension {
   private TelemetryStatsInfo telemetryStatsInfo = null;

   @JsonIgnore
   private TelemetryStatsInfo getStatsInfo() {
      return this.telemetryStatsInfo;
   }

   @JsonIgnore
   @VisibleForTesting
   void setStatsInfo(TelemetryStatsInfo telemetryStatsInfo) {
      this.telemetryStatsInfo = telemetryStatsInfo;
   }

   final AbstractStatsExtension rollAndPopulateStatsInfo(ActiveStats as) {
      AbstractStatsExtension ret = this.roll(as);
      ret.setStatsInfo(this.getStatsInfo());
      return ret;
   }

   final AbstractStatsExtension snapshotAndPopulateStatsInfo() {
      AbstractStatsExtension ret = this.snapshot();
      ret.setStatsInfo(this.getStatsInfo());
      return ret;
   }

   public final void doWithStatsInfoStructuralLock(Runnable runnable) {
      this.getStatsInfo().doWithLock(runnable, false);
   }

   public final String hashPipelineId(String pipelineId) {
      return this.getStatsInfo().hashPipelineId(pipelineId);
   }

   @JsonIgnore
   public String getName() {
      return this.getClass().getSimpleName();
   }

   protected abstract String getVersion();

   protected abstract void setVersion(String var1);

   protected abstract AbstractStatsExtension roll(ActiveStats var1);

   protected abstract StatsBeanExtension report();

   protected abstract AbstractStatsExtension snapshot();

   protected void startSystem(ActiveStats activeStats) {
   }

   protected void stopSystem(ActiveStats activeStats) {
   }

   protected void createPipeline(ActiveStats activeStats, String pipelineId) {
   }

   protected void previewPipeline(ActiveStats activeStats, String pipelineId) {
   }

   protected void startPipeline(ActiveStats activeStats, PipelineConfiguration pipeline) {
   }

   protected void stopPipeline(ActiveStats activeStats, PipelineConfiguration pipeline) {
   }

   protected void previewStatusChanged(ActiveStats activeStats, PreviewStatus previewStatus, Previewer previewer) {
      this.previewStatusChanged(previewStatus, previewer);
   }

   /** @deprecated */
   @Deprecated
   protected void previewStatusChanged(PreviewStatus previewStatus, Previewer previewer) {
   }

   protected void pipelineStatusChanged(ActiveStats activeStats, PipelineStatus pipelineStatus, PipelineConfiguration conf, Pipeline pipeline) {
      this.pipelineStatusChanged(pipelineStatus, conf, pipeline);
   }

   /** @deprecated */
   @Deprecated
   protected void pipelineStatusChanged(PipelineStatus pipelineStatus, PipelineConfiguration conf, Pipeline pipeline) {
   }
}
