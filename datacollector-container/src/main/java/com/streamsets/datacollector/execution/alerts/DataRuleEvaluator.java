package com.streamsets.datacollector.execution.alerts;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.EvictingQueue;
import com.streamsets.datacollector.alerts.AlertsUtil;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.config.DriftRuleDefinition;
import com.streamsets.datacollector.config.RuleDefinition;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.datacollector.el.ElFunctionDefinition;
import com.streamsets.datacollector.el.RuleELRegistry;
import com.streamsets.datacollector.event.json.CounterJson;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.runner.common.SampledRecord;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.LaneResolver;
import com.streamsets.datacollector.util.AggregatorUtil;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ObserverException;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataRuleEvaluator {
   private static final Logger LOG = LoggerFactory.getLogger(DataRuleEvaluator.class);
   private static final String USER_PREFIX = "user.";
   private static final Map DATA_RULES_EL_DEFS = createDataRulesElDefs();
   public static final String PIPELINE_CONTEXT = "PIPELINE";
   public static final String RULE_ID_CONTEXT = "RULE_ID";
   private final MetricRegistry metrics;
   private final RuleDefinitionsConfigBean ruleDefinitionsConfigBean;
   private final Configuration configuration;
   private final Map pipelineELContext;
   private final DataRuleDefinition dataRuleDefinition;
   private final AlertManager alertManager;
   private final String name;
   private final String rev;
   private final MetricRegistryJson metricRegistryJson;
   private final BlockingQueue statsQueue;

   private static List createElFunctionIdx(String setName) {
      List defs = ConcreteELDefinitionExtractor.get().extractFunctions(RuleELRegistry.getRuleELs(setName), Utils.formatL("DataRules set '{}'", new Object[]{setName}));
      List idx = new ArrayList();
      Iterator var3 = defs.iterator();

      while(var3.hasNext()) {
         ElFunctionDefinition f = (ElFunctionDefinition)var3.next();
         idx.add(f.getIndex());
      }

      return idx;
   }

   private static List createElConstantIdx(String setName) {
      List defs = ConcreteELDefinitionExtractor.get().extractConstants(RuleELRegistry.getRuleELs(setName), Utils.formatL("DataRules set '{}'", new Object[]{setName}));
      List idx = new ArrayList();
      Iterator var3 = defs.iterator();

      while(var3.hasNext()) {
         ElConstantDefinition f = (ElConstantDefinition)var3.next();
         idx.add(f.getIndex());
      }

      return idx;
   }

   private static Map createDataRulesElDefs() {
      Map defs = new HashMap();
      String[] var1 = RuleELRegistry.getFamilies();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         String setName = var1[var3];
         Map setDefs = new HashMap();
         setDefs.put("elFunctionDefinitions", createElFunctionIdx(setName));
         setDefs.put("elConstantDefinitions", createElConstantIdx(setName));
         defs.put(setName, setDefs);
      }

      return defs;
   }

   public DataRuleEvaluator(String name, String rev, MetricRegistry metrics, AlertManager alertManager, RuleDefinitionsConfigBean ruleDefinitionsConfigBean, Map pipelineELContext, DataRuleDefinition dataRuleDefinition, Configuration configuration, MetricRegistryJson metricRegistryJson, BlockingQueue statsQueue) {
      this.name = name;
      this.rev = rev;
      this.metrics = metrics;
      this.ruleDefinitionsConfigBean = ruleDefinitionsConfigBean;
      this.pipelineELContext = pipelineELContext;
      this.dataRuleDefinition = dataRuleDefinition;
      this.configuration = configuration;
      this.alertManager = alertManager;
      this.metricRegistryJson = metricRegistryJson;
      this.statsQueue = statsQueue;
   }

   public void evaluateRule(List sampleRecords, String lane, Map ruleToSampledRecordsMap) {
      if (this.dataRuleDefinition.isEnabled() && sampleRecords != null && sampleRecords.size() > 0) {
         ELVariables elVars = new ELVariables();
         elVars.addContextVariable("PIPELINE", this.pipelineELContext);
         elVars.addContextVariable("RULE_ID", this.dataRuleDefinition.getId());
         EvictingQueue sampledRecords = (EvictingQueue)ruleToSampledRecordsMap.get(this.dataRuleDefinition.getId());
         int matchingRecordCount;
         int evaluatedRecordCount;
         if (sampledRecords == null) {
            matchingRecordCount = this.configuration.get("observer.sampled.records.cache.size", 100);
            evaluatedRecordCount = this.dataRuleDefinition.getSamplingRecordsToRetain();
            if (evaluatedRecordCount > matchingRecordCount) {
               evaluatedRecordCount = matchingRecordCount;
            }

            sampledRecords = EvictingQueue.create(evaluatedRecordCount);
            ruleToSampledRecordsMap.put(this.dataRuleDefinition.getId(), sampledRecords);
         }

         matchingRecordCount = 0;
         evaluatedRecordCount = 0;
         List alertTextForMatchRecords = new ArrayList();
         Iterator var9 = sampleRecords.iterator();

         while(var9.hasNext()) {
            Record r = (Record)var9.next();
            ++evaluatedRecordCount;
            boolean success = this.evaluate(elVars, r, this.dataRuleDefinition.getCondition(), this.dataRuleDefinition.getId());
            if (success) {
               alertTextForMatchRecords.add(this.resolveAlertText(elVars, r, this.dataRuleDefinition));
               sampledRecords.add(new SampledRecord(r, true));
               ++matchingRecordCount;
            } else {
               sampledRecords.add(new SampledRecord(r, false));
            }
         }

         if (this.dataRuleDefinition.isAlertEnabled()) {
            Counter evaluatedRecordCounter = MetricsConfigurator.getCounter(this.metrics, LaneResolver.getPostFixedLaneForObserver(lane));
            if (evaluatedRecordCounter == null) {
               evaluatedRecordCounter = MetricsConfigurator.createCounter(this.metrics, LaneResolver.getPostFixedLaneForObserver(lane), this.name, this.rev);
               if (this.metricRegistryJson != null) {
                  CounterJson counterJson = (CounterJson)this.metricRegistryJson.getCounters().get(LaneResolver.getPostFixedLaneForObserver(lane) + ".counter");
                  evaluatedRecordCounter.inc(counterJson.getCount());
               }
            }

            Counter matchingRecordCounter = MetricsConfigurator.getCounter(this.metrics, "user." + this.dataRuleDefinition.getId());
            if (matchingRecordCounter == null) {
               matchingRecordCounter = MetricsConfigurator.createCounter(this.metrics, "user." + this.dataRuleDefinition.getId(), this.name, this.rev);
               if (this.metricRegistryJson != null) {
                  CounterJson counterJson = (CounterJson)this.metricRegistryJson.getCounters().get("user." + this.dataRuleDefinition.getId() + ".counter");
                  matchingRecordCounter.inc(counterJson.getCount());
               }
            }

            evaluatedRecordCounter.inc((long)evaluatedRecordCount);
            matchingRecordCounter.inc((long)matchingRecordCount);

            double threshold;
            try {
               threshold = Double.parseDouble(this.dataRuleDefinition.getThresholdValue());
            } catch (NumberFormatException var15) {
               LOG.error("Error interpreting threshold '{}' as a number", this.dataRuleDefinition.getThresholdValue(), var15);
               return;
            }

            label86:
            switch (this.dataRuleDefinition.getThresholdType()) {
               case COUNT:
                  if (!((double)matchingRecordCounter.getCount() > threshold)) {
                     break;
                  }

                  if (this.dataRuleDefinition instanceof DriftRuleDefinition) {
                     if (this.isStatAggregationEnabled()) {
                        this.createAndEnqueDataRuleRecord(this.dataRuleDefinition, evaluatedRecordCount, matchingRecordCount, alertTextForMatchRecords);
                     } else {
                        Iterator var13 = alertTextForMatchRecords.iterator();

                        while(true) {
                           if (!var13.hasNext()) {
                              break label86;
                           }

                           String alertText = (String)var13.next();
                           this.alertManager.alert((Object)matchingRecordCounter.getCount(), (RuleDefinitionsConfigBean)this.ruleDefinitionsConfigBean, (RuleDefinition)AlertManagerHelper.cloneRuleWithResolvedAlertText(this.dataRuleDefinition, alertText));
                        }
                     }
                  } else {
                     if (!(this.dataRuleDefinition instanceof DataRuleDefinition)) {
                        throw new RuntimeException(Utils.format("Unexpected RuleDefinition class '{}'", new Object[]{this.dataRuleDefinition.getClass().getName()}));
                     }

                     if (this.isStatAggregationEnabled()) {
                        this.createAndEnqueDataRuleRecord(this.dataRuleDefinition, evaluatedRecordCount, matchingRecordCount, alertTextForMatchRecords);
                     } else {
                        this.alertManager.alert((Object)matchingRecordCounter.getCount(), (RuleDefinitionsConfigBean)this.ruleDefinitionsConfigBean, (RuleDefinition)AlertManagerHelper.cloneRuleWithResolvedAlertText(this.dataRuleDefinition, (String)alertTextForMatchRecords.get(0)));
                     }
                  }
                  break;
               case PERCENTAGE:
                  if ((double)matchingRecordCounter.getCount() * 100.0 / (double)evaluatedRecordCounter.getCount() > threshold && evaluatedRecordCounter.getCount() >= this.dataRuleDefinition.getMinVolume()) {
                     if (this.isStatAggregationEnabled()) {
                        this.createAndEnqueDataRuleRecord(this.dataRuleDefinition, evaluatedRecordCount, matchingRecordCount, alertTextForMatchRecords);
                     } else {
                        this.alertManager.alert((Object)matchingRecordCounter.getCount(), (RuleDefinitionsConfigBean)this.ruleDefinitionsConfigBean, (RuleDefinition)AlertManagerHelper.cloneRuleWithResolvedAlertText(this.dataRuleDefinition, (String)alertTextForMatchRecords.get(0)));
                     }
                  }
            }
         }

         if (this.dataRuleDefinition.isMeterEnabled() && matchingRecordCount > 0) {
            Meter meter = MetricsConfigurator.getMeter(this.metrics, "user." + this.dataRuleDefinition.getId());
            if (meter == null) {
               meter = MetricsConfigurator.createMeter(this.metrics, "user." + this.dataRuleDefinition.getId(), this.name, this.rev);
            }

            ((Meter)meter).mark((long)matchingRecordCount);
         }
      }

   }

   @VisibleForTesting
   boolean evaluate(ELVariables elVars, Record record, String el, String id) {
      try {
         return AlertsUtil.evaluateRecord(record, el, elVars, new ELEvaluator("el", false, ConcreteELDefinitionExtractor.get(), RuleELRegistry.getRuleELs(this.dataRuleDefinition.getFamily())));
      } catch (ObserverException var6) {
         LOG.error("Error processing rule definition '{}', reason: {}", new Object[]{id, var6.toString(), var6});
         this.alertManager.alertException(var6.toString(), this.dataRuleDefinition);
         return false;
      }
   }

   @VisibleForTesting
   String resolveAlertText(ELVars elVars, Record record, DataRuleDefinition ruleDef) {
      try {
         String alertText = ruleDef.getAlertText();
         if (alertText == null) {
            alertText = "";
         }

         ELEvaluator elEval = new ELEvaluator("alertInfo", false, ConcreteELDefinitionExtractor.get(), RuleELRegistry.getRuleELs("alert"));
         RecordEL.setRecordInContext(elVars, record);
         return (String)elEval.eval(elVars, alertText, String.class);
      } catch (ELEvalException var6) {
         String msg = Utils.format("Error resolving rule '{}' alert text '{}', reason: {}", new Object[]{ruleDef.getId(), ruleDef.getAlertText(), var6.toString()});
         LOG.error(msg, var6);
         this.alertManager.alertException(msg, this.dataRuleDefinition);
         return "[Could not resolve alert info]: " + ruleDef.getAlertText();
      }
   }

   @VisibleForTesting
   DataRuleDefinition getDataRuleDefinition() {
      return this.dataRuleDefinition;
   }

   public static Map getELDefinitions() {
      return DATA_RULES_EL_DEFS;
   }

   private void createAndEnqueDataRuleRecord(DataRuleDefinition dataRuleDefinition, int evaluatedRecordCount, int matchingRecordCount, List alertTextForMatchRecords) {
      AggregatorUtil.enqueStatsRecord(AggregatorUtil.createDataRuleRecord(dataRuleDefinition.getId(), dataRuleDefinition.getLane(), (long)evaluatedRecordCount, (long)matchingRecordCount, alertTextForMatchRecords, dataRuleDefinition instanceof DriftRuleDefinition), this.statsQueue, this.configuration);
   }

   private boolean isStatAggregationEnabled() {
      return null != this.statsQueue;
   }
}
