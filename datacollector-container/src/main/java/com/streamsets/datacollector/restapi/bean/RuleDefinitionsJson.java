package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.RuleDefinitions;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class RuleDefinitionsJson {
   private final RuleDefinitions ruleDefinitions;

   @JsonCreator
   public RuleDefinitionsJson(
           @JsonProperty("schemaVersion") int schemaVersion,
           @JsonProperty("version") int version,
           @JsonProperty("metricsRuleDefinitions") List<MetricsRuleDefinitionJson> metricsRuleDefinitionJsons,
           @JsonProperty("dataRuleDefinitions") List<DataRuleDefinitionJson> dataRuleDefinitionJsons,
           @JsonProperty("driftRuleDefinitions") List<DriftRuleDefinitionJson> driftRuleDefinitionJsons,
           @JsonProperty("emailIds") List<String> emailIds,
           @JsonProperty("uuid") UUID uuid,
           @JsonProperty("configuration") List<ConfigConfigurationJson> configuration) {
      this.ruleDefinitions = new RuleDefinitions(schemaVersion, version, BeanHelper.unwrapMetricRuleDefinitions(metricsRuleDefinitionJsons), BeanHelper.unwrapDataRuleDefinitions(dataRuleDefinitionJsons), BeanHelper.unwrapDriftRuleDefinitions(driftRuleDefinitionJsons), emailIds, uuid, BeanHelper.unwrapConfigConfiguration(configuration));
   }

   public RuleDefinitionsJson(RuleDefinitions ruleDefinitions) {
      this.ruleDefinitions = ruleDefinitions;
   }

   public int getSchemaVersion() {
      return this.ruleDefinitions.getSchemaVersion();
   }

   public int getVersion() {
      return this.ruleDefinitions.getVersion();
   }

   public List<MetricsRuleDefinitionJson> getMetricsRuleDefinitions() {
      return BeanHelper.wrapMetricRuleDefinitions(this.ruleDefinitions.getMetricsRuleDefinitions());
   }

   public List<DataRuleDefinitionJson> getDataRuleDefinitions() {
      return BeanHelper.wrapDataRuleDefinitions(this.ruleDefinitions.getDataRuleDefinitions());
   }

   public List<DriftRuleDefinitionJson> getDriftRuleDefinitions() {
      return BeanHelper.wrapDriftRuleDefinitions(this.ruleDefinitions.getDriftRuleDefinitions());
   }

   public List<RuleIssueJson> getRuleIssues() {
      return BeanHelper.wrapRuleIssues(this.ruleDefinitions.getRuleIssues());
   }

   public void setRuleIssues(List<RuleIssueJson> ruleIssueJsons) {
   }

   public UUID getUuid() {
      return this.ruleDefinitions.getUuid();
   }

   public List<ConfigConfigurationJson> getConfiguration() {
      return BeanHelper.wrapConfigConfiguration(this.ruleDefinitions.getConfiguration());
   }

   public List<IssueJson> getConfigIssues() {
      return BeanHelper.wrapIssues(this.ruleDefinitions.getConfigIssues());
   }

   public void setConfigIssues(List<IssueJson> configIssues) {
   }

   @JsonIgnore
   public RuleDefinitions getRuleDefinitions() {
      return this.ruleDefinitions;
   }
}
