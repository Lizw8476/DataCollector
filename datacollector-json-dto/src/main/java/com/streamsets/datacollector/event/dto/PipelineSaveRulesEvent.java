package com.streamsets.datacollector.event.dto;

public class PipelineSaveRulesEvent extends PipelineBaseEvent {
   private String ruleDefinitions;

   public PipelineSaveRulesEvent() {
   }

   public PipelineSaveRulesEvent(String name, String rev, String user, String ruleDefinitions) {
      super(name, rev, user);
      this.ruleDefinitions = ruleDefinitions;
   }

   public void setRuleDefinitions(String ruleDefinitions) {
      this.ruleDefinitions = ruleDefinitions;
   }

   public String getRuleDefinitions() {
      return this.ruleDefinitions;
   }
}
