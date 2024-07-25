package com.streamsets.datacollector.config.json;

public class PipelineConfigAndRulesJson {
   private String pipelineConfig;
   private String pipelineRules;

   public String getPipelineConfig() {
      return this.pipelineConfig;
   }

   public void setPipelineConfig(String pipelineConfig) {
      this.pipelineConfig = pipelineConfig;
   }

   public String getPipelineRules() {
      return this.pipelineRules;
   }

   public void setPipelineRules(String pipelineRules) {
      this.pipelineRules = pipelineRules;
   }
}
