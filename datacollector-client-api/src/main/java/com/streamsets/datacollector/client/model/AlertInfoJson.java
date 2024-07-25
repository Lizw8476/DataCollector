package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class AlertInfoJson {
   private Gauge gauge = null;
   private String pipelineName = null;
   private RuleDefinition ruleDefinition = null;

   @ApiModelProperty("")
   @JsonProperty("gauge")
   public Gauge getGauge() {
      return this.gauge;
   }

   public void setGauge(Gauge gauge) {
      this.gauge = gauge;
   }

   @ApiModelProperty("")
   @JsonProperty("pipelineName")
   public String getPipelineName() {
      return this.pipelineName;
   }

   public void setPipelineName(String pipelineName) {
      this.pipelineName = pipelineName;
   }

   @ApiModelProperty("")
   @JsonProperty("ruleDefinition")
   public RuleDefinition getRuleDefinition() {
      return this.ruleDefinition;
   }

   public void setRuleDefinition(RuleDefinition ruleDefinition) {
      this.ruleDefinition = ruleDefinition;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class AlertInfoJson {\n");
      sb.append("    gauge: ").append(StringUtil.toIndentedString(this.gauge)).append("\n");
      sb.append("    pipelineName: ").append(StringUtil.toIndentedString(this.pipelineName)).append("\n");
      sb.append("    ruleDefinition: ").append(StringUtil.toIndentedString(this.ruleDefinition)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
