package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.pipeline.api.impl.Utils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class MetricsRuleDefinitionJson {
   private final MetricsRuleDefinition metricsRuleDefinition;

   @JsonCreator
   public MetricsRuleDefinitionJson(@JsonProperty("id") String id, @JsonProperty("alertText") String alertText, @JsonProperty("metricId") String metricId, @JsonProperty("metricType") MetricTypeJson metricType, @JsonProperty("metricElement") MetricElementJson metricElementJson, @JsonProperty("condition") String condition, @JsonProperty("sendEmail") boolean sendEmail, @JsonProperty("enabled") boolean enabled, @JsonProperty("timestamp") long timestamp) {
      this.metricsRuleDefinition = new MetricsRuleDefinition(id, alertText, metricId, BeanHelper.unwrapMetricType(metricType), BeanHelper.unwrapMetricElement(metricElementJson), condition, sendEmail, enabled, timestamp);
   }

   public MetricsRuleDefinitionJson(MetricsRuleDefinition metricsRuleDefinition) {
      Utils.checkNotNull(metricsRuleDefinition, "metricsRuleDefinition");
      this.metricsRuleDefinition = metricsRuleDefinition;
   }

   public String getId() {
      return this.metricsRuleDefinition.getId();
   }

   public String getAlertText() {
      return this.metricsRuleDefinition.getAlertText();
   }

   public String getCondition() {
      return this.metricsRuleDefinition.getCondition();
   }

   public boolean isSendEmail() {
      return this.metricsRuleDefinition.isSendEmail();
   }

   public boolean isEnabled() {
      return this.metricsRuleDefinition.isEnabled();
   }

   public boolean isValid() {
      return this.metricsRuleDefinition.isValid();
   }

   public String getMetricId() {
      return this.metricsRuleDefinition.getMetricId();
   }

   public MetricElementJson getMetricElement() {
      return BeanHelper.wrapMetricElement(this.metricsRuleDefinition.getMetricElement());
   }

   public MetricTypeJson getMetricType() {
      return BeanHelper.wrapMetricType(this.metricsRuleDefinition.getMetricType());
   }

   public long getTimestamp() {
      return this.metricsRuleDefinition.getTimestamp();
   }

   @JsonIgnore
   public MetricsRuleDefinition getMetricsRuleDefinition() {
      return this.metricsRuleDefinition;
   }
}
