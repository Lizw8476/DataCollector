package com.streamsets.datacollector.execution.runner.common;

import com.codahale.metrics.MetricRegistry;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.EvictingQueue;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.alerts.AlertManager;
import com.streamsets.datacollector.execution.alerts.DataRuleEvaluator;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.production.DataRulesEvaluationRequest;
import com.streamsets.datacollector.runner.production.PipelineErrorNotificationRequest;
import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import com.streamsets.datacollector.util.AggregatorUtil;
import com.streamsets.datacollector.util.Configuration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataObserverRunner {
   private static final Logger LOG = LoggerFactory.getLogger(DataObserverRunner.class);
   private static final String USER_PREFIX = "user.";
   private RulesConfigurationChangeRequest rulesConfigurationChangeRequest;
   private final Map ruleToSampledRecordsMap;
   private final MetricRegistry metrics;
   private final AlertManager alertManager;
   private final Configuration configuration;
   private final String name;
   private final String rev;
   private MetricRegistryJson metricRegistryJson;
   private final Map pipelineELContext;
   private BlockingQueue startsAggregatorQueue;
   private Map resolvedParameters;

   DataObserverRunner(String name, String rev, MetricRegistry metrics, AlertManager alertManager, Configuration configuration, Map resolvedParameters) {
      this.metrics = metrics;
      this.ruleToSampledRecordsMap = new HashMap();
      this.configuration = configuration;
      this.alertManager = alertManager;
      this.name = name;
      this.rev = rev;
      this.pipelineELContext = new HashMap();
      this.resolvedParameters = resolvedParameters;
   }

   void setStatsQueue(BlockingQueue startsAggregatorQueue) {
      this.startsAggregatorQueue = startsAggregatorQueue;
   }

   void handleDataRulesEvaluationRequest(DataRulesEvaluationRequest dataRulesEvaluationRequest) {
      Map snapshot = dataRulesEvaluationRequest.getSnapshot();
      Iterator var3 = snapshot.entrySet().iterator();

      label39:
      while(true) {
         String lane;
         Map ruleIdToSampledRecords;
         List dataRuleDefinitions;
         do {
            if (!var3.hasNext()) {
               return;
            }

            Map.Entry e = (Map.Entry)var3.next();
            lane = (String)e.getKey();
            ruleIdToSampledRecords = (Map)e.getValue();
            dataRuleDefinitions = (List)this.rulesConfigurationChangeRequest.getLaneToDataRuleMap().get(lane);
         } while(dataRuleDefinitions == null);

         Iterator var8 = dataRuleDefinitions.iterator();

         while(true) {
            while(true) {
               if (!var8.hasNext()) {
                  continue label39;
               }

               DataRuleDefinition dataRuleDefinition = (DataRuleDefinition)var8.next();
               List sampledRecords = (List)ruleIdToSampledRecords.get(dataRuleDefinition.getId());
               if (dataRuleDefinition.isEnabled() && sampledRecords != null && sampledRecords.size() > 0) {
                  RuleDefinitionsConfigBean ruleDefinitionsConfigBean = PipelineBeanCreator.get().createRuleDefinitionsConfigBean(this.rulesConfigurationChangeRequest.getRuleDefinitions(), new ArrayList(), this.resolvedParameters);
                  DataRuleEvaluator dataRuleEvaluator = new DataRuleEvaluator(this.name, this.rev, this.metrics, this.alertManager, ruleDefinitionsConfigBean, this.pipelineELContext, dataRuleDefinition, this.configuration, this.metricRegistryJson, this.startsAggregatorQueue);
                  dataRuleEvaluator.evaluateRule(sampledRecords, lane, this.ruleToSampledRecordsMap);
               } else if (!dataRuleDefinition.isEnabled()) {
                  EvictingQueue records = (EvictingQueue)this.ruleToSampledRecordsMap.get(dataRuleDefinition.getId());
                  if (records != null) {
                     records.clear();
                  }
               }
            }
         }
      }
   }

   public void handleConfigurationChangeRequest(RulesConfigurationChangeRequest rulesConfigurationChangeRequest) {
      this.rulesConfigurationChangeRequest = rulesConfigurationChangeRequest;
      Iterator var2 = rulesConfigurationChangeRequest.getRulesToRemove().keySet().iterator();

      EvictingQueue records;
      while(var2.hasNext()) {
         String ruleId = (String)var2.next();
         MetricsConfigurator.removeMeter(this.metrics, "user." + ruleId, this.name, this.rev);
         MetricsConfigurator.removeCounter(this.metrics, "user." + ruleId, this.name, this.rev);
         records = (EvictingQueue)this.ruleToSampledRecordsMap.get(ruleId);
         if (records != null) {
            records.clear();
         }
      }

      if (this.startsAggregatorQueue != null) {
         this.startsAggregatorQueue.offer(AggregatorUtil.createConfigChangeRequestRecord(rulesConfigurationChangeRequest, this.resolvedParameters));
      }

      var2 = rulesConfigurationChangeRequest.getRulesWithSampledRecordSizeChanges().entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry e = (Map.Entry)var2.next();
         if (this.ruleToSampledRecordsMap.get(e.getKey()) != null) {
            records = (EvictingQueue)this.ruleToSampledRecordsMap.get(e.getKey());
            int newSize = (Integer)e.getValue();
            int maxSize = this.configuration.get("observer.sampled.records.cache.size", 100);
            if (newSize > maxSize) {
               newSize = maxSize;
            }

            EvictingQueue newQueue = EvictingQueue.create(newSize);
            newQueue.addAll(records);
            this.ruleToSampledRecordsMap.put((String)e.getKey(), newQueue);
         }
      }

   }

   public void handlePipelineErrorNotificationRequest(PipelineErrorNotificationRequest request) {
      RulesConfigurationChangeRequest rulesConfigurationChangeRequest = this.rulesConfigurationChangeRequest;
      if (rulesConfigurationChangeRequest == null) {
         LOG.error("Cannot send alert for throwable due to null RulesConfigurationChangeRequest: " + request.getThrowable(), request.getThrowable());
      } else {
         RuleDefinitionsConfigBean ruleDefinitionsConfigBean = PipelineBeanCreator.get().createRuleDefinitionsConfigBean(rulesConfigurationChangeRequest.getRuleDefinitions(), new ArrayList(), this.resolvedParameters);
         List emailIds = ruleDefinitionsConfigBean.emailIDs;
         if (emailIds != null && !emailIds.isEmpty()) {
            this.alertManager.alert(emailIds, ruleDefinitionsConfigBean.errorInformationLevel, request.getThrowable());
         }
      }

   }

   public List getSampledRecords(String ruleId, int size) {
      if (this.ruleToSampledRecordsMap.get(ruleId) != null) {
         return (List)(((EvictingQueue)this.ruleToSampledRecordsMap.get(ruleId)).size() > size ? (new CopyOnWriteArrayList((Collection)this.ruleToSampledRecordsMap.get(ruleId))).subList(0, size) : new CopyOnWriteArrayList((Collection)this.ruleToSampledRecordsMap.get(ruleId)));
      } else {
         return Collections.emptyList();
      }
   }

   @VisibleForTesting
   public RulesConfigurationChangeRequest getRulesConfigurationChangeRequest() {
      return this.rulesConfigurationChangeRequest;
   }

   public void setMetricRegistryJson(MetricRegistryJson metricRegistryJson) {
      this.metricRegistryJson = metricRegistryJson;
   }
}
