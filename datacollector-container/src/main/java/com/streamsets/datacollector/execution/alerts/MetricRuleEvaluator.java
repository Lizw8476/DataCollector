package com.streamsets.datacollector.execution.alerts;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.datacollector.config.RuleDefinition;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.util.ObserverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MetricRuleEvaluator {
   private static final Logger LOG = LoggerFactory.getLogger(MetricRuleEvaluator.class);
   private final MetricsRuleDefinition metricsRuleDefinition;
   private final MetricRegistry metrics;
   private final RuleDefinitionsConfigBean ruleDefinitionsConfigBean;
   private final AlertManager alertManager;
   private final long pipelineStartTime;

   public MetricRuleEvaluator(MetricsRuleDefinition metricsRuleDefinition, MetricRegistry metricRegistry, AlertManager alertManager, RuleDefinitionsConfigBean ruleDefinitionsConfigBean, long pipelineStartTime) {
      this.metricsRuleDefinition = metricsRuleDefinition;
      this.metrics = metricRegistry;
      this.ruleDefinitionsConfigBean = ruleDefinitionsConfigBean;
      this.alertManager = alertManager;
      this.pipelineStartTime = pipelineStartTime;
   }

   public void checkForAlerts() {
      if (this.metricsRuleDefinition.isEnabled()) {
         try {
            Object value = MetricRuleEvaluatorHelper.getMetricValue(this.metrics, this.metricsRuleDefinition.getMetricId(), this.metricsRuleDefinition.getMetricType(), this.metricsRuleDefinition.getMetricElement());
            if (value != null && MetricRuleEvaluatorHelper.evaluate(this.pipelineStartTime, value, this.metricsRuleDefinition.getCondition())) {
               this.alertManager.alert((Object)value, (RuleDefinitionsConfigBean)this.ruleDefinitionsConfigBean, (RuleDefinition)this.metricsRuleDefinition);
            }
         } catch (ObserverException var2) {
            LOG.error("Error processing metric definition alert '{}', reason: {}", new Object[]{this.metricsRuleDefinition.getId(), var2.toString(), var2});
            this.alertManager.alertException(var2.toString(), this.metricsRuleDefinition);
         }
      }

   }
}
