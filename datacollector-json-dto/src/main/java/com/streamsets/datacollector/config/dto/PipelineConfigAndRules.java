package com.streamsets.datacollector.config.dto;

public class PipelineConfigAndRules {
   private String pipelineConfig;
   private String pipelineRules;

   public PipelineConfigAndRules() {
   }

   public PipelineConfigAndRules(String pipelineConfig, String pipelineRules) {
      this.pipelineConfig = pipelineConfig;
      this.pipelineRules = pipelineRules;
   }

   public void setPipelineConfig(String pipelineConfig) {
      this.pipelineConfig = pipelineConfig;
   }

   public void setPipelineRules(String pipelineRules) {
      this.pipelineRules = pipelineRules;
   }

   public String getPipelineConfig() {
      return this.pipelineConfig;
   }

   public String getPipelineRules() {
      return this.pipelineRules;
   }
}
