package com.streamsets.datacollector.config;

public class MetricsRuleDefinition extends RuleDefinition {
   private final String metricId;
   private final MetricType metricType;
   private final MetricElement metricElement;

   public MetricsRuleDefinition(String id, String alertText, String metricId, MetricType metricType, MetricElement metricElement, String condition, boolean sendEmail, boolean enabled, long timestamp) {
      super("METRICS", id, condition, alertText, sendEmail, enabled, timestamp);
      this.metricId = metricId;
      this.metricType = metricType;
      this.metricElement = metricElement;
   }

   public String getMetricId() {
      return this.metricId;
   }

   public MetricElement getMetricElement() {
      return this.metricElement;
   }

   public MetricType getMetricType() {
      return this.metricType;
   }
}
