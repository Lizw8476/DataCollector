package com.streamsets.datacollector.execution.runner.common;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.alerts.AlertsUtil;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.execution.alerts.AlertManager;
import com.streamsets.datacollector.execution.alerts.MetricRuleEvaluator;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import com.streamsets.datacollector.util.Configuration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class MetricsObserverRunner {
   private RulesConfigurationChangeRequest currentChangeRequest;
   private volatile RulesConfigurationChangeRequest newChangeRequest;
   private final MetricRegistry metrics;
   private final AlertManager alertManager;
   private final String name;
   private final String rev;
   private final boolean statsAggregationEnabled;
   private Map resolvedParameters;
   private long pipelineStartTime;

   public MetricsObserverRunner(String name, String rev, boolean statsAggregationEnabled, MetricRegistry metrics, AlertManager alertManager, Map resolvedParameters, Configuration configuration, RuntimeInfo runtimeInfo) {
      this.metrics = metrics;
      this.alertManager = alertManager;
      this.name = name;
      this.rev = rev;
      this.statsAggregationEnabled = statsAggregationEnabled;
      this.resolvedParameters = resolvedParameters;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   public void setPipelineStartTime(long pipelineStartTime) {
      this.pipelineStartTime = pipelineStartTime;
   }

   public void evaluate() {
      if (!this.statsAggregationEnabled) {
         RulesConfigurationChangeRequest tempNewChangeRequest = this.newChangeRequest;
         if (tempNewChangeRequest != null && tempNewChangeRequest != this.currentChangeRequest) {
            this.currentChangeRequest = tempNewChangeRequest;
            Iterator var2 = this.currentChangeRequest.getMetricAlertsToRemove().iterator();

            while(var2.hasNext()) {
               String alertId = (String)var2.next();
               MetricsConfigurator.removeGauge(this.metrics, AlertsUtil.getAlertGaugeName(alertId), this.name, this.rev);
            }
         }

         if (this.currentChangeRequest != null) {
            List metricsRuleDefinitions = this.currentChangeRequest.getRuleDefinitions().getMetricsRuleDefinitions();
            if (metricsRuleDefinitions != null) {
               RuleDefinitionsConfigBean ruleDefinitionsConfigBean = PipelineBeanCreator.get().createRuleDefinitionsConfigBean(this.currentChangeRequest.getRuleDefinitions(), new ArrayList(), this.resolvedParameters);
               Iterator var4 = metricsRuleDefinitions.iterator();

               while(var4.hasNext()) {
                  MetricsRuleDefinition metricsRuleDefinition = (MetricsRuleDefinition)var4.next();
                  MetricRuleEvaluator metricAlertsHelper = new MetricRuleEvaluator(metricsRuleDefinition, this.metrics, this.alertManager, ruleDefinitionsConfigBean, this.pipelineStartTime);
                  metricAlertsHelper.checkForAlerts();
               }
            }
         }

      }
   }

   public void setRulesConfigurationChangeRequest(RulesConfigurationChangeRequest rulesConfigurationChangeRequest) {
      this.newChangeRequest = rulesConfigurationChangeRequest;
   }
}
