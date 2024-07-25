package com.streamsets.datacollector.execution.runner.common;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.Pipe;
import com.streamsets.datacollector.runner.production.DataRulesEvaluationRequest;
import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.Record;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionObserver implements Observer {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionObserver.class);
   private final Configuration configuration;
   private BlockingQueue<Object> observeRequests;
   private final MetricsObserverRunner metricsObserverRunner;
   private volatile RulesConfigurationChangeRequest currentConfig;
   private volatile RulesConfigurationChangeRequest newConfig;

   /*A lane has multiple rules with different sampling percentages.
    Pick the one with highest sampling %, say n and generate n integers between 0 and 99.
    All other rules for that lane pick a subset of numbers from that generated list based on their sampling %.
    Maintain a record counter per lane that counts the records that flows through it.
    If the counter matches a generated number, that record is picked uo, cloned and sent for evaluation.
    This map holds the n generated numbers for the rule with max sampling % */
   private final ThreadLocal<Map<String, Set<Integer>>> laneToMaxRecordIndexMap;
   /*This map holds the generated numbers for each rule, which is selected from the n generated numbers for the rule
   with max sampling %.*/
   private final ThreadLocal<Map<String, Set<Integer>>> ruleIdToRecordIndexMap;
   /*This map holds the count of records that have flown though that lane. The counter is reset when it reaches 100*/
   private final ThreadLocal<Map<String, Integer>> laneToRecordCounterMap;
   /*Contains integers between 0 and 99 and n random numbers are selected by shuffling this list and picking the first
   n*/
   private final ThreadLocal<List<Integer>> randomNumberSampleSpace;

   @Inject
   public ProductionObserver(Configuration configuration, MetricsObserverRunner metricsObserverRunner) {
      this.configuration = configuration;
      this.metricsObserverRunner = metricsObserverRunner;
      this.laneToMaxRecordIndexMap = ThreadLocal.withInitial(HashMap::new);
      this.ruleIdToRecordIndexMap = ThreadLocal.withInitial(HashMap::new);
      this.laneToRecordCounterMap = ThreadLocal.withInitial(HashMap::new);
      this.randomNumberSampleSpace = ThreadLocal.withInitial(() -> {
         List<Integer> randomNumberSampleSpace = new ArrayList<>(100);

         for(int i = 0; i < 100; ++i) {
            randomNumberSampleSpace.add(i);
         }

         return randomNumberSampleSpace;
      });
   }

   public void setObserveRequests(BlockingQueue observeRequests) {
      this.observeRequests = observeRequests;
   }

   public void setPipelineStartTime(long pipelineStartTime) {
      this.metricsObserverRunner.setPipelineStartTime(pipelineStartTime);
   }

   public void reconfigure() {
      if (this.currentConfig != this.newConfig) {
         this.currentConfig = this.newConfig;
         boolean offered = false;
         LOG.debug("Reconfiguring");
         if (this.metricsObserverRunner != null) {
            this.metricsObserverRunner.setRulesConfigurationChangeRequest(this.currentConfig);
         }

         while(!offered) {
            offered = this.observeRequests.offer(this.currentConfig);
         }

         LOG.debug("Reconfigured");
      }

   }

   public boolean isObserving(List lanes) {
      if (this.currentConfig != null && this.currentConfig.getLaneToDataRuleMap() != null) {
         Iterator var2 = lanes.iterator();

         while(var2.hasNext()) {
            String lane = (String)var2.next();
            if (this.currentConfig.getLaneToDataRuleMap().containsKey(lane)) {
               return true;
            }
         }
      }

      return false;
   }

   public void observe(Pipe pipe, Map snapshot) {
      Map laneToRecordsMap = new HashMap();
      Map ruleIdToRecordsMap = new HashMap();
      Map laneToRecordsSizeMap = new HashMap();

      String lane;
      for(Iterator var6 = snapshot.entrySet().iterator(); var6.hasNext(); laneToRecordsMap.put(lane, ruleIdToRecordsMap)) {
         Map.Entry entry = (Map.Entry)var6.next();
         lane = (String)entry.getKey();
         List allRecords = (List)entry.getValue();
         laneToRecordsSizeMap.put(lane, allRecords.size());
         List dataRuleDefinitions = (List)this.currentConfig.getLaneToDataRuleMap().get(lane);
         if (dataRuleDefinitions != null) {
            Map sampleRecords = this.getSampleRecords(dataRuleDefinitions, allRecords, lane);
            Iterator var12 = sampleRecords.entrySet().iterator();

            while(var12.hasNext()) {
               Map.Entry e = (Map.Entry)var12.next();
               ruleIdToRecordsMap.put((String)e.getKey(), (List)e.getValue());
            }
         }
      }

      boolean offered;
      try {
         offered = this.observeRequests.offer(new DataRulesEvaluationRequest(laneToRecordsMap, laneToRecordsSizeMap), (long)this.configuration.get("observer.queue.offer.max.wait.time.ms", 1000), TimeUnit.MILLISECONDS);
      } catch (InterruptedException var14) {
         offered = false;
      }

      if (!offered) {
         LOG.error("Dropping DataRules Evaluation Request as observer queue is full. Please resize the observer queue or decrease the sampling percentage.");
      }

   }

   public void setConfiguration(RulesConfigurationChangeRequest rulesConfigurationChangeRequest) {
      this.newConfig = rulesConfigurationChangeRequest;
   }

   @VisibleForTesting
   Map getSampleRecords(List dataRuleDefinitions, List allRecords, String lane) {
      int recordCounter = 0;
      if (((Map)this.laneToRecordCounterMap.get()).containsKey(lane)) {
         recordCounter = (Integer)((Map)this.laneToRecordCounterMap.get()).get(lane);
      } else {
         ((Map)this.laneToRecordCounterMap.get()).put(lane, recordCounter);
      }

      Map sampledRecordsMap = new HashMap();
      Set recordIndexToPickup;
      if (((Map)this.laneToMaxRecordIndexMap.get()).containsKey(lane)) {
         recordIndexToPickup = (Set)((Map)this.laneToMaxRecordIndexMap.get()).get(lane);
      } else {
         recordIndexToPickup = this.getRecordsToPickUp(dataRuleDefinitions);
         ((Map)this.laneToMaxRecordIndexMap.get()).put(lane, recordIndexToPickup);
      }

      Iterator var7 = allRecords.iterator();

      while(true) {
         do {
            if (!var7.hasNext()) {
               ((Map)this.laneToRecordCounterMap.get()).put(lane, recordCounter);
               return sampledRecordsMap;
            }

            Record record = (Record)var7.next();
            if (recordIndexToPickup.contains(recordCounter)) {
               Record recordClone = ((RecordImpl)record).clone();
               Iterator var10 = dataRuleDefinitions.iterator();

               while(var10.hasNext()) {
                  DataRuleDefinition d = (DataRuleDefinition)var10.next();
                  Set recordsToPickup;
                  if (((Map)this.ruleIdToRecordIndexMap.get()).containsKey(d.getId())) {
                     recordsToPickup = (Set)((Map)this.ruleIdToRecordIndexMap.get()).get(d.getId());
                  } else {
                     recordsToPickup = this.getRecordsToPickUp(recordIndexToPickup, (int)d.getSamplingPercentage());
                     ((Map)this.ruleIdToRecordIndexMap.get()).put(d.getId(), recordsToPickup);
                  }

                  if (recordsToPickup.contains(recordCounter)) {
                     List sampledRecords = (List)sampledRecordsMap.get(d.getId());
                     if (sampledRecords == null) {
                        sampledRecords = new ArrayList();
                        sampledRecordsMap.put(d.getId(), sampledRecords);
                     }

                     ((List)sampledRecords).add(recordClone);
                  }
               }
            }

            ++recordCounter;
         } while(recordCounter != 100);

         recordCounter = 0;
         Iterator var14 = dataRuleDefinitions.iterator();

         while(var14.hasNext()) {
            DataRuleDefinition d = (DataRuleDefinition)var14.next();
            ((Map)this.ruleIdToRecordIndexMap.get()).remove(d.getId());
         }

         ((Map)this.laneToMaxRecordIndexMap.get()).remove(lane);
      }
   }

   private Set getRecordsToPickUp(List dataRuleDefinitions) {
      double percentage = 0.0;
      Iterator var4 = dataRuleDefinitions.iterator();

      while(var4.hasNext()) {
         DataRuleDefinition dataRuleDefinition = (DataRuleDefinition)var4.next();
         if (dataRuleDefinition.getSamplingPercentage() > percentage) {
            percentage = dataRuleDefinition.getSamplingPercentage();
         }
      }

      Set recordsToPickup = new HashSet();
      Collections.shuffle((List)this.randomNumberSampleSpace.get());
      recordsToPickup.addAll(((List)this.randomNumberSampleSpace.get()).subList(0, (int)percentage));
      return recordsToPickup;
   }

   private Set getRecordsToPickUp(Set recordIndexToPickup, int samplePercentage) {
      Set recordsToPickup = new HashSet();
      Iterator iterator = recordIndexToPickup.iterator();

      for(int counter = 0; iterator.hasNext() && counter < samplePercentage; ++counter) {
         recordsToPickup.add((Integer)iterator.next());
      }

      return recordsToPickup;
   }
}
