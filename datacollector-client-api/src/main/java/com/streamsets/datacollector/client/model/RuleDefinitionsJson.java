package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
public class RuleDefinitionsJson {
   private String schemaVersion = null;
   private String version = null;
   private List<MetricsRuleDefinitionJson> metricsRuleDefinitions = new ArrayList<>();
   private List<DataRuleDefinitionJson> dataRuleDefinitions = new ArrayList<>();
   private List<DriftRuleDefinitionJson> driftRuleDefinitions = new ArrayList<>();
   private List<String> emailIds = new ArrayList<>();
   private String uuid = null;
   private List<RuleIssueJson> ruleIssues = new ArrayList<>();
   private List<ConfigConfigurationJson> configuration = new ArrayList<>();
   private List<IssueJson> configIssues = new ArrayList<>();

   @ApiModelProperty("")
   @JsonProperty("schemaVersion")
   public String getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(String schemaVersion) {
      this.schemaVersion = this.uuid;
   }

   @ApiModelProperty("")
   @JsonProperty("version")
   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   @ApiModelProperty("")
   @JsonProperty("metricsRuleDefinitions")
   public List<MetricsRuleDefinitionJson> getMetricsRuleDefinitions() {
      return this.metricsRuleDefinitions;
   }

   public void setMetricsRuleDefinitions(List<MetricsRuleDefinitionJson> metricsRuleDefinitions) {
      this.metricsRuleDefinitions = metricsRuleDefinitions;
   }

   @ApiModelProperty("")
   @JsonProperty("dataRuleDefinitions")
   public List<DataRuleDefinitionJson> getDataRuleDefinitions() {
      return this.dataRuleDefinitions;
   }

   public void setDataRuleDefinitions(List<DataRuleDefinitionJson> dataRuleDefinitions) {
      this.dataRuleDefinitions = dataRuleDefinitions;
   }

   @ApiModelProperty("")
   @JsonProperty("driftRuleDefinitions")
   public List<DriftRuleDefinitionJson> getDriftRuleDefinitions() {
      return this.driftRuleDefinitions;
   }

   public void setDriftRuleDefinitions(List<DriftRuleDefinitionJson> driftRuleDefinitions) {
      this.driftRuleDefinitions = driftRuleDefinitions;
   }

   @ApiModelProperty("")
   @JsonProperty("emailIds")
   public List<String> getEmailIds() {
      return this.emailIds;
   }

   public void setEmailIds(List<String> emailIds) {
      this.emailIds = emailIds;
   }

   @ApiModelProperty("")
   @JsonProperty("uuid")
   public String getUuid() {
      return this.uuid;
   }

   public void setUuid(String uuid) {
      this.uuid = uuid;
   }

   @ApiModelProperty("")
   @JsonProperty("ruleIssues")
   public List<RuleIssueJson> getRuleIssues() {
      return this.ruleIssues;
   }

   public void setRuleIssues(List<RuleIssueJson> ruleIssues) {
      this.ruleIssues = ruleIssues;
   }

   @ApiModelProperty("")
   @JsonProperty("configuration")
   public List<ConfigConfigurationJson> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(List<ConfigConfigurationJson> configuration) {
      this.configuration = configuration;
   }

   @ApiModelProperty("")
   @JsonProperty("configIssues")
   public List<IssueJson> getConfigIssues() {
      return this.configIssues;
   }

   public void setConfigIssues(List<IssueJson> configIssues) {
      this.configIssues = configIssues;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class RuleDefinitionsJson {\n");
      sb.append("    schemaVersion: ").append(StringUtil.toIndentedString(this.schemaVersion)).append("\n");
      sb.append("    version: ").append(StringUtil.toIndentedString(this.version)).append("\n");
      sb.append("    metricsRuleDefinitions: ").append(StringUtil.toIndentedString(this.metricsRuleDefinitions)).append("\n");
      sb.append("    dataRuleDefinitions: ").append(StringUtil.toIndentedString(this.dataRuleDefinitions)).append("\n");
      sb.append("    driftRuleDefinitions: ").append(StringUtil.toIndentedString(this.driftRuleDefinitions)).append("\n");
      sb.append("    emailIds: ").append(StringUtil.toIndentedString(this.emailIds)).append("\n");
      sb.append("    uuid: ").append(StringUtil.toIndentedString(this.uuid)).append("\n");
      sb.append("    ruleIssues: ").append(StringUtil.toIndentedString(this.ruleIssues)).append("\n");
      sb.append("    configuration: ").append(StringUtil.toIndentedString(this.configuration)).append("\n");
      sb.append("    configIssues: ").append(StringUtil.toIndentedString(this.configIssues)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
