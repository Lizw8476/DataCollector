package com.streamsets.datacollector.event.json;

public class PipelineSaveRulesEventJson extends PipelineBaseEventJson {
   private String ruleDefinitions;

   public String getRuleDefinitions() {
      return this.ruleDefinitions;
   }

   public void setRuleDefinitions(String ruleDefinitions) {
      this.ruleDefinitions = ruleDefinitions;
   }
}
