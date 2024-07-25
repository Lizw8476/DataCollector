package com.streamsets.datacollector.creation;

public class PipelineBean {
   private final PipelineConfigBean config;
   private final StageBean origin;
   private final PipelineStageBeans stages;
   private final StageBean errorStage;
   private final StageBean statsAggregatorStage;
   private final PipelineStageBeans startEventStages;
   private final PipelineStageBeans stopEventStages;

   PipelineBean(PipelineConfigBean config, StageBean origin, PipelineStageBeans stages, StageBean errorStage, StageBean statsAggregatorStage, PipelineStageBeans startEventStages, PipelineStageBeans stopEventStages) {
      this.config = config;
      this.origin = origin;
      this.stages = stages;
      this.errorStage = errorStage;
      this.statsAggregatorStage = statsAggregatorStage;
      this.startEventStages = startEventStages;
      this.stopEventStages = stopEventStages;
   }

   public PipelineConfigBean getConfig() {
      return this.config;
   }

   public StageBean getOrigin() {
      return this.origin;
   }

   public PipelineStageBeans getPipelineStageBeans() {
      return this.stages;
   }

   public StageBean getErrorStage() {
      return this.errorStage;
   }

   public StageBean getStatsAggregatorStage() {
      return this.statsAggregatorStage;
   }

   public PipelineStageBeans getStartEventStages() {
      return this.startEventStages;
   }

   public PipelineStageBeans getStopEventStages() {
      return this.stopEventStages;
   }
}
