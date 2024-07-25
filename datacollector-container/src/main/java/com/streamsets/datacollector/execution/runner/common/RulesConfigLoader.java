package com.streamsets.datacollector.execution.runner.common;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.runner.LaneResolver;
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.AggregatorUtil;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import javax.inject.Named;

public class RulesConfigLoader {
   private final Configuration configuration;
   private final PipelineStoreTask pipelineStoreTask;
   private final String pipelineName;
   private final String revision;
   private RuleDefinitions previousRuleDefinitions;
   private BlockingQueue statsQueue;

   public RulesConfigLoader(@Named("name") String name, @Named("rev") String rev, PipelineStoreTask pipelineStoreTask, Configuration configuration) {
      this.pipelineStoreTask = pipelineStoreTask;
      this.pipelineName = name;
      this.revision = rev;
      this.configuration = configuration;
   }

   public void setStatsQueue(BlockingQueue statsQueue) {
      this.statsQueue = statsQueue;
   }

   public RuleDefinitions load(Observer observer) throws InterruptedException, PipelineException {
      RuleDefinitions newRuleDefinitions = this.pipelineStoreTask.retrieveRules(this.pipelineName, this.revision);
      if (newRuleDefinitions != this.previousRuleDefinitions) {
         RulesConfigurationChangeRequest rulesConfigurationChangeRequest = this.detectChanges(this.previousRuleDefinitions, newRuleDefinitions);
         observer.setConfiguration(rulesConfigurationChangeRequest);
      }

      this.previousRuleDefinitions = newRuleDefinitions;
      return newRuleDefinitions;
   }

   @VisibleForTesting
   RulesConfigurationChangeRequest detectChanges(RuleDefinitions previousRuleDefinitions, RuleDefinitions newRuleDefinitions) throws InterruptedException {
      Map rulesToRemove = new HashMap();
      Set pipelineAlertsToRemove = new HashSet();
      Map rulesWithSampledRecordSizeChanges = new HashMap();
      if (previousRuleDefinitions != null) {
         this.detectDataRuleChanges(previousRuleDefinitions.getAllDataRuleDefinitions(), newRuleDefinitions.getAllDataRuleDefinitions(), rulesToRemove, rulesWithSampledRecordSizeChanges);
         this.detectMetricRuleChanges(previousRuleDefinitions.getMetricsRuleDefinitions(), newRuleDefinitions.getMetricsRuleDefinitions(), pipelineAlertsToRemove);
      } else {
         this.pushNewRulesToStatsQueue(newRuleDefinitions);
      }

      Map laneToDataRule = new HashMap();

      DataRuleDefinition dataRuleDefinition;
      Object dataRuleDefinitions;
      for(Iterator var7 = newRuleDefinitions.getAllDataRuleDefinitions().iterator(); var7.hasNext(); ((List)dataRuleDefinitions).add(dataRuleDefinition)) {
         dataRuleDefinition = (DataRuleDefinition)var7.next();
         String lane = LaneResolver.getPostFixedLaneForObserver(dataRuleDefinition.getLane());
         dataRuleDefinitions = (List)laneToDataRule.get(lane);
         if (dataRuleDefinitions == null) {
            dataRuleDefinitions = new ArrayList();
            laneToDataRule.put(lane, dataRuleDefinitions);
         }
      }

      RulesConfigurationChangeRequest rulesConfigurationChangeRequest = new RulesConfigurationChangeRequest(newRuleDefinitions, rulesToRemove, pipelineAlertsToRemove, laneToDataRule, rulesWithSampledRecordSizeChanges);
      return rulesConfigurationChangeRequest;
   }

   private void pushNewRulesToStatsQueue(RuleDefinitions newRuleDefinitions) {
      if (this.isStatAggregationEnabled()) {
         Iterator var2 = newRuleDefinitions.getAllDataRuleDefinitions().iterator();

         while(var2.hasNext()) {
            DataRuleDefinition d = (DataRuleDefinition)var2.next();
            AggregatorUtil.enqueStatsRecord(AggregatorUtil.createDataRuleChangeRecord(d), this.statsQueue, this.configuration);
         }

         var2 = newRuleDefinitions.getMetricsRuleDefinitions().iterator();

         while(var2.hasNext()) {
            MetricsRuleDefinition m = (MetricsRuleDefinition)var2.next();
            AggregatorUtil.enqueStatsRecord(AggregatorUtil.createMetricRuleChangeRecord(m), this.statsQueue, this.configuration);
         }
      }

   }

   private void detectMetricRuleChanges(List oldMetricsRuleDefinitions, List newMetricsRuleDefinitions, Set alertsToRemove) {
      if (newMetricsRuleDefinitions != null && oldMetricsRuleDefinitions != null) {
         Iterator var4 = oldMetricsRuleDefinitions.iterator();

         while(var4.hasNext()) {
            MetricsRuleDefinition oldMetricAlertDefinition = (MetricsRuleDefinition)var4.next();
            boolean found = false;
            Iterator var7 = newMetricsRuleDefinitions.iterator();

            while(var7.hasNext()) {
               MetricsRuleDefinition newMetricAlertDefinition = (MetricsRuleDefinition)var7.next();
               if (oldMetricAlertDefinition.getId().equals(newMetricAlertDefinition.getId())) {
                  found = true;
                  if (oldMetricAlertDefinition.isEnabled() && !newMetricAlertDefinition.isEnabled()) {
                     alertsToRemove.add(oldMetricAlertDefinition.getMetricId());
                     if (this.isStatAggregationEnabled()) {
                        AggregatorUtil.enqueStatsRecord(AggregatorUtil.createMetricRuleDisabledRecord(newMetricAlertDefinition), this.statsQueue, this.configuration);
                     }
                  }

                  if (this.hasAlertChanged(oldMetricAlertDefinition, newMetricAlertDefinition)) {
                     alertsToRemove.add(oldMetricAlertDefinition.getMetricId());
                     if (this.isStatAggregationEnabled()) {
                        AggregatorUtil.enqueStatsRecord(AggregatorUtil.createMetricRuleChangeRecord(newMetricAlertDefinition), this.statsQueue, this.configuration);
                     }
                  }
               }
            }

            if (!found) {
               alertsToRemove.add(oldMetricAlertDefinition.getMetricId());
               if (this.isStatAggregationEnabled()) {
                  AggregatorUtil.enqueStatsRecord(AggregatorUtil.createMetricRuleDisabledRecord(oldMetricAlertDefinition), this.statsQueue, this.configuration);
               }
            }
         }
      }

   }

   private void detectDataRuleChanges(List oldRuleDefinitions, List newRuleDefinitions, Map rulesToRemove, Map rulesToResizeSamplingRecords) {
      if (newRuleDefinitions != null && oldRuleDefinitions != null) {
         Iterator var5 = oldRuleDefinitions.iterator();

         label56:
         while(var5.hasNext()) {
            DataRuleDefinition oldRuleDefinition = (DataRuleDefinition)var5.next();
            boolean found = false;
            Iterator var8 = newRuleDefinitions.iterator();

            while(true) {
               DataRuleDefinition newRuleDefinition;
               do {
                  if (!var8.hasNext()) {
                     if (!found) {
                        rulesToRemove.put(oldRuleDefinition.getId(), oldRuleDefinition.getLane());
                        if (this.isStatAggregationEnabled()) {
                           AggregatorUtil.enqueStatsRecord(AggregatorUtil.createDataRuleDisabledRecord(oldRuleDefinition), this.statsQueue, this.configuration);
                        }
                     }
                     continue label56;
                  }

                  newRuleDefinition = (DataRuleDefinition)var8.next();
               } while(!oldRuleDefinition.getId().equals(newRuleDefinition.getId()));

               found = true;
               if (oldRuleDefinition.isEnabled() && !newRuleDefinition.isEnabled()) {
                  rulesToRemove.put(oldRuleDefinition.getId(), oldRuleDefinition.getLane());
                  if (this.isStatAggregationEnabled()) {
                     AggregatorUtil.enqueStatsRecord(AggregatorUtil.createDataRuleDisabledRecord(newRuleDefinition), this.statsQueue, this.configuration);
                  }
               }

               if (this.hasRuleChanged(oldRuleDefinition, newRuleDefinition) && (oldRuleDefinition.isAlertEnabled() || oldRuleDefinition.isMeterEnabled())) {
                  rulesToRemove.put(oldRuleDefinition.getId(), oldRuleDefinition.getLane());
                  if (this.isStatAggregationEnabled()) {
                     AggregatorUtil.enqueStatsRecord(AggregatorUtil.createDataRuleChangeRecord(newRuleDefinition), this.statsQueue, this.configuration);
                  }
               }

               if (this.hasSamplingSizeChanged(oldRuleDefinition, newRuleDefinition)) {
                  rulesToResizeSamplingRecords.put(newRuleDefinition.getId(), newRuleDefinition.getSamplingRecordsToRetain());
               }
            }
         }
      }

   }

   private boolean hasSamplingSizeChanged(DataRuleDefinition oldRuleDefinition, DataRuleDefinition newRuleDefinition) {
      boolean noChange = true;
      if (newRuleDefinition.isEnabled() && oldRuleDefinition.getSamplingRecordsToRetain() != newRuleDefinition.getSamplingRecordsToRetain()) {
         noChange = false;
      }

      return !noChange;
   }

   private boolean hasRuleChanged(DataRuleDefinition oldDataRuleDefinition, DataRuleDefinition newDataRuleDefinition) {
      boolean noChange = true;
      if (newDataRuleDefinition.isEnabled()) {
         noChange &= this.areStringsSame(oldDataRuleDefinition.getLane(), newDataRuleDefinition.getLane());
         noChange &= this.areStringsSame(oldDataRuleDefinition.getCondition(), newDataRuleDefinition.getCondition());
         noChange &= this.areStringsSame(oldDataRuleDefinition.getThresholdValue(), newDataRuleDefinition.getThresholdValue());
         noChange &= this.areStringsSame(String.valueOf(oldDataRuleDefinition.getMinVolume()), String.valueOf(newDataRuleDefinition.getMinVolume()));
         noChange &= this.areStringsSame(String.valueOf(oldDataRuleDefinition.getSamplingPercentage()), String.valueOf(newDataRuleDefinition.getSamplingPercentage()));
         noChange &= this.areStringsSame(oldDataRuleDefinition.getThresholdType().name(), newDataRuleDefinition.getThresholdType().name());
         noChange &= oldDataRuleDefinition.isEnabled() && newDataRuleDefinition.isEnabled();
      }

      return !noChange;
   }

   private boolean hasAlertChanged(MetricsRuleDefinition oldMetricsRuleDefinition, MetricsRuleDefinition newMetricsRuleDefinition) {
      boolean noChange = true;
      if (newMetricsRuleDefinition.isEnabled()) {
         noChange &= this.areStringsSame(oldMetricsRuleDefinition.getMetricId(), newMetricsRuleDefinition.getMetricId());
         noChange &= this.areStringsSame(oldMetricsRuleDefinition.getCondition(), newMetricsRuleDefinition.getCondition());
         noChange &= this.areStringsSame(oldMetricsRuleDefinition.getMetricType().name(), newMetricsRuleDefinition.getMetricType().name());
         noChange &= this.areStringsSame(oldMetricsRuleDefinition.getMetricElement().name(), newMetricsRuleDefinition.getMetricElement().name());
         noChange &= oldMetricsRuleDefinition.isEnabled() && newMetricsRuleDefinition.isEnabled();
      }

      return !noChange;
   }

   private boolean areStringsSame(String lhs, String rhs) {
      if (lhs != null) {
         return rhs == null ? false : lhs.equals(rhs);
      } else {
         return false;
      }
   }

   void setPreviousRuleDefinitions(RuleDefinitions previousRuleDefinitions) {
      this.previousRuleDefinitions = previousRuleDefinitions;
   }

   private boolean isStatAggregationEnabled() {
      return null != this.statsQueue;
   }
}
