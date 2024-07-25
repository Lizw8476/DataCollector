package com.streamsets.datacollector.runner.production;

import com.streamsets.datacollector.config.RuleDefinitions;
import java.util.Map;
import java.util.Set;

public class RulesConfigurationChangeRequest {
   private final RuleDefinitions ruleDefinitions;
   private final Map laneToDataRuleMap;
   private final Set metricAlertsToRemove;
   private final Map rulesToRemove;
   private final Map rulesWithSampledRecordSizeChanges;

   public RulesConfigurationChangeRequest(RuleDefinitions ruleDefinitions, Map rulesToRemove, Set metricAlertsToRemove, Map laneToDataRuleMap, Map rulesWithSampledRecordSizeChanges) {
      this.ruleDefinitions = ruleDefinitions;
      this.rulesToRemove = rulesToRemove;
      this.metricAlertsToRemove = metricAlertsToRemove;
      this.laneToDataRuleMap = laneToDataRuleMap;
      this.rulesWithSampledRecordSizeChanges = rulesWithSampledRecordSizeChanges;
   }

   public RuleDefinitions getRuleDefinitions() {
      return this.ruleDefinitions;
   }

   public Map getRulesToRemove() {
      return this.rulesToRemove;
   }

   public Set getMetricAlertsToRemove() {
      return this.metricAlertsToRemove;
   }

   public Map getLaneToDataRuleMap() {
      return this.laneToDataRuleMap;
   }

   public Map getRulesWithSampledRecordSizeChanges() {
      return this.rulesWithSampledRecordSizeChanges;
   }
}
