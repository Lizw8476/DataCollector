package com.streamsets.datacollector.execution.alerts;

import com.codahale.metrics.Gauge;
import com.streamsets.datacollector.config.RuleDefinition;

public class AlertInfo {
   private final String pipelineName;
   private final RuleDefinition ruleDefinition;
   private final Gauge gauge;

   public AlertInfo(String pipelineName, RuleDefinition ruleDefinition, Gauge gauge) {
      this.pipelineName = pipelineName;
      this.ruleDefinition = ruleDefinition;
      this.gauge = gauge;
   }

   public String getPipelineName() {
      return this.pipelineName;
   }

   public RuleDefinition getRuleDefinition() {
      return this.ruleDefinition;
   }

   public Gauge getGauge() {
      return this.gauge;
   }
}
