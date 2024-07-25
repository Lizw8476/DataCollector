package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.bundles.BundleContentGeneratorDefinition;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.datacollector.el.ElFunctionArgumentDefinition;
import com.streamsets.datacollector.el.ElFunctionDefinition;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.execution.alerts.AlertInfo;
import com.streamsets.datacollector.execution.runner.common.SampledRecord;
import com.streamsets.datacollector.record.HeaderImpl;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.runner.preview.PreviewPipelineOutput;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineRevInfo;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.datacollector.validation.RuleIssue;
import com.streamsets.pipeline.api.*;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BeanHelper {
   private BeanHelper() {
   }

   public static PipelineStateJson wrapPipelineState(PipelineState pipelineState) {
      return pipelineState == null ? null : new PipelineStateJson(pipelineState, false);
   }

   public static PipelineStateJson wrapPipelineState(PipelineState pipelineState, boolean ignoreMetrics) {
      return pipelineState == null ? null : new PipelineStateJson(pipelineState, ignoreMetrics);
   }

   public static List<PipelineStateJson> wrapPipelineStatesNewAPI(List pipelineStates, boolean ignoreMetrics) {
      if (pipelineStates == null) {
         return null;
      } else {
         List<PipelineStateJson> states = new ArrayList(pipelineStates.size());
         Iterator var3 = pipelineStates.iterator();

         while(var3.hasNext()) {
            PipelineState p = (PipelineState)var3.next();
            states.add(wrapPipelineState(p, ignoreMetrics));
         }

         return states;
      }
   }

   public static List<PipelineState> unwrapPipelineStatesNewAPI(List<PipelineStateJson> pipelineStateJsons) {
      if (pipelineStateJsons == null) {
         return null;
      } else {
         List states = new ArrayList(pipelineStateJsons.size());
         Iterator var2 = pipelineStateJsons.iterator();

         while(var2.hasNext()) {
            PipelineStateJson p = (PipelineStateJson)var2.next();
            states.add(p.getPipelineState());
         }

         return states;
      }
   }

   public static List<PipelineInfoJson> wrapPipelineInfo(List<PipelineInfo> pipelines) {
      if (pipelines == null) {
         return null;
      } else {
         List pipelineInfoJson = new ArrayList(pipelines.size());
         Iterator var2 = pipelines.iterator();

         while(var2.hasNext()) {
            PipelineInfo p = (PipelineInfo)var2.next();
            pipelineInfoJson.add(new PipelineInfoJson(p));
         }

         return pipelineInfoJson;
      }
   }

   public static List<SnapshotInfoJson> wrapSnapshotInfoNewAPI(List<SnapshotInfo> snapshotInfoList) {
      if (snapshotInfoList == null) {
         return null;
      } else {
         List snapshotInfoJsonList = new ArrayList(snapshotInfoList.size());
         Iterator var2 = snapshotInfoList.iterator();

         while(var2.hasNext()) {
            SnapshotInfo p = (SnapshotInfo)var2.next();
            snapshotInfoJsonList.add(new SnapshotInfoJson(p));
         }

         return snapshotInfoJsonList;
      }
   }

   public static SnapshotInfoJson wrapSnapshotInfoNewAPI(SnapshotInfo snapshotInfo) {
      return snapshotInfo == null ? null : new SnapshotInfoJson(snapshotInfo);
   }

   public static ConfigConfigurationJson wrapConfigConfiguration(Config config) {
      return config == null ? null : new ConfigConfigurationJson(config);
   }

   public static List<ConfigConfigurationJson> wrapConfigConfiguration(List<Config> config) {
      if (config == null) {
         return Collections.emptyList();
      } else {
         List unwrappedConfig = new ArrayList(config.size());
         Iterator var2 = config.iterator();

         while(var2.hasNext()) {
            Config c = (Config)var2.next();
            unwrappedConfig.add(new ConfigConfigurationJson(c));
         }

         return unwrappedConfig;
      }
   }

   public static Map<String, List<Object>> wrapDependencyMap(Map<String, DependencyDescriptor> dependencyMap, Boolean matchValues) {
      if (dependencyMap == null) {
         return null;
      } else {
         Map dependencyMapJson = new HashMap();
         Iterator var3 = dependencyMap.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry e = (Map.Entry)var3.next();
            if (matchValues.equals(((DependencyDescriptor)e.getValue()).getMatch())) {
               dependencyMapJson.put((String)e.getKey(), ((DependencyDescriptor)e.getValue()).getValues());
            }
         }

         return dependencyMapJson;
      }
   }

   public static Map<String, DependencyDescriptor> unwrapDependencyMap(Map<String, List<Object>> dependencyMap, Boolean matchValues) {
      if (dependencyMap == null) {
         return null;
      } else {
         Map fullDependencyMap = new HashMap();
         Iterator var3 = dependencyMap.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry e = (Map.Entry)var3.next();
            fullDependencyMap.put((String)e.getKey(), new DependencyDescriptor(matchValues, (List)e.getValue()));
         }

         return fullDependencyMap;
      }
   }

   public static List<Config> unwrapConfigConfiguration(List<ConfigConfigurationJson> configConfigurationJson) {
      if (configConfigurationJson == null) {
         return null;
      } else {
         List unwrappedConfig = new ArrayList(configConfigurationJson.size());
         Iterator<ConfigConfigurationJson> var2 = configConfigurationJson.iterator();

         while(var2.hasNext()) {
            ConfigConfigurationJson c = var2.next();
            unwrappedConfig.add(c.getConfigConfiguration());
         }

         return unwrappedConfig;
      }
   }

   public static List<StageConfiguration> unwrapStageConfigurations(List<StageConfigurationJson> stageConfigurationJson) {
      if (stageConfigurationJson == null) {
         return null;
      } else {
         List configs = new ArrayList(stageConfigurationJson.size());
         Iterator var2 = stageConfigurationJson.iterator();

         while(var2.hasNext()) {
            StageConfigurationJson s = (StageConfigurationJson)var2.next();
            configs.add(s.getStageConfiguration());
         }

         return configs;
      }
   }

   public static StageConfiguration unwrapStageConfiguration(StageConfigurationJson stageConfigurationJson) {
      return stageConfigurationJson == null ? null : stageConfigurationJson.getStageConfiguration();
   }

   public static List<PipelineFragmentConfiguration> unwrapPipelineFragementConfigurations(List<PipelineFragmentConfigurationJson> fragmentConfigurationJson) {
      if (fragmentConfigurationJson == null) {
         return null;
      } else {
         List configs = new ArrayList(fragmentConfigurationJson.size());
         Iterator var2 = fragmentConfigurationJson.iterator();

         while(var2.hasNext()) {
            PipelineFragmentConfigurationJson s = (PipelineFragmentConfigurationJson)var2.next();
            configs.add(s.getFragmentConfiguration());
         }

         return configs;
      }
   }

   public static List<PipelineFragmentConfigurationJson> wrapPipelineFragmentConfigurations(List<PipelineFragmentConfiguration> fragmentConfigurations) {
      if (fragmentConfigurations == null) {
         return null;
      } else {
         List configs = new ArrayList(fragmentConfigurations.size());
         Iterator var2 = fragmentConfigurations.iterator();

         while(var2.hasNext()) {
            PipelineFragmentConfiguration s = (PipelineFragmentConfiguration)var2.next();
            configs.add(new PipelineFragmentConfigurationJson(s));
         }

         return configs;
      }
   }

   public static List<StageConfigurationJson> wrapStageConfigurations(List<StageConfiguration> stageConfiguration) {
      if (stageConfiguration == null) {
         return null;
      } else {
         List configs = new ArrayList(stageConfiguration.size());
         Iterator var2 = stageConfiguration.iterator();

         while(var2.hasNext()) {
            StageConfiguration s = (StageConfiguration)var2.next();
            configs.add(new StageConfigurationJson(s));
         }

         return configs;
      }
   }

   public static StageConfigurationJson wrapStageConfiguration(StageConfiguration stageConfiguration) {
      return stageConfiguration == null ? null : new StageConfigurationJson(stageConfiguration);
   }

   public static List<MetricsRuleDefinitionJson> wrapMetricRuleDefinitions(List<MetricsRuleDefinition> metricsRuleDefinitions) {
      if (metricsRuleDefinitions == null) {
         return null;
      } else {
         List metricsRuleDefinitionJsonList = new ArrayList(metricsRuleDefinitions.size());
         Iterator var2 = metricsRuleDefinitions.iterator();

         while(var2.hasNext()) {
            MetricsRuleDefinition m = (MetricsRuleDefinition)var2.next();
            metricsRuleDefinitionJsonList.add(new MetricsRuleDefinitionJson(m));
         }

         return metricsRuleDefinitionJsonList;
      }
   }

   public static List<MetricsRuleDefinition> unwrapMetricRuleDefinitions(List<MetricsRuleDefinitionJson> metricsRuleDefinitionJsons) {
      if (metricsRuleDefinitionJsons == null) {
         return null;
      } else {
         List metricsRuleDefinitionList = new ArrayList(metricsRuleDefinitionJsons.size());
         Iterator var2 = metricsRuleDefinitionJsons.iterator();

         while(var2.hasNext()) {
            MetricsRuleDefinitionJson m = (MetricsRuleDefinitionJson)var2.next();
            metricsRuleDefinitionList.add(m.getMetricsRuleDefinition());
         }

         return metricsRuleDefinitionList;
      }
   }

   public static List<DataRuleDefinitionJson> wrapDataRuleDefinitions(List<DataRuleDefinition> dataRuleDefinitions) {
      if (dataRuleDefinitions == null) {
         return null;
      } else {
         List dataRuleDefinitionJsonList = new ArrayList(dataRuleDefinitions.size());
         Iterator var2 = dataRuleDefinitions.iterator();

         while(var2.hasNext()) {
            DataRuleDefinition d = (DataRuleDefinition)var2.next();
            dataRuleDefinitionJsonList.add(new DataRuleDefinitionJson(d));
         }

         return dataRuleDefinitionJsonList;
      }
   }

   public static List<DataRuleDefinition> unwrapDataRuleDefinitions(List<DataRuleDefinitionJson> dataRuleDefinitionJsons) {
      if (dataRuleDefinitionJsons == null) {
         return null;
      } else {
         List dataRuleDefinitionList = new ArrayList(dataRuleDefinitionJsons.size());
         Iterator var2 = dataRuleDefinitionJsons.iterator();

         while(var2.hasNext()) {
            DataRuleDefinitionJson m = (DataRuleDefinitionJson)var2.next();
            dataRuleDefinitionList.add(m.getDataRuleDefinition());
         }

         return dataRuleDefinitionList;
      }
   }

   public static List<DriftRuleDefinitionJson> wrapDriftRuleDefinitions(List<DriftRuleDefinition> rules) {
      if (rules == null) {
         return null;
      } else {
         List rulesJson = new ArrayList(rules.size());
         Iterator var2 = rules.iterator();

         while(var2.hasNext()) {
            DriftRuleDefinition d = (DriftRuleDefinition)var2.next();
            rulesJson.add(new DriftRuleDefinitionJson(d));
         }

         return rulesJson;
      }
   }

   public static List<DriftRuleDefinition> unwrapDriftRuleDefinitions(List<DriftRuleDefinitionJson> rulesJson) {
      if (rulesJson == null) {
         return null;
      } else {
         List rules = new ArrayList(rulesJson.size());
         Iterator var2 = rulesJson.iterator();

         while(var2.hasNext()) {
            DriftRuleDefinitionJson m = (DriftRuleDefinitionJson)var2.next();
            rules.add(m.getDriftRuleDefinition());
         }

         return rules;
      }
   }

   public static PipelineConfigurationJson wrapPipelineConfiguration(PipelineConfiguration pipelineConfiguration) {
      return pipelineConfiguration == null ? null : new PipelineConfigurationJson(pipelineConfiguration);
   }

   public static PipelineConfiguration unwrapPipelineConfiguration(PipelineConfigurationJson pipelineConfigurationJson) {
      return pipelineConfigurationJson == null ? null : pipelineConfigurationJson.getPipelineConfiguration();
   }

   public static PipelineFragmentConfigurationJson wrapPipelineFragmentConfiguration(PipelineFragmentConfiguration pipelineFragmentConfiguration) {
      return pipelineFragmentConfiguration == null ? null : new PipelineFragmentConfigurationJson(pipelineFragmentConfiguration);
   }

   public static PipelineFragmentConfiguration unwrapPipelineFragmentConfiguration(PipelineFragmentConfigurationJson pipelineFragmentConfigurationJson) {
      return pipelineFragmentConfigurationJson == null ? null : pipelineFragmentConfigurationJson.getFragmentConfiguration();
   }

   public static PipelineInfo unwrapPipelineInfo(PipelineInfoJson pipelineInfoJson) {
      return pipelineInfoJson == null ? null : pipelineInfoJson.getPipelineInfo();
   }

   public static PipelineInfoJson wrapPipelineInfo(PipelineInfo pipelineInfo) {
      return pipelineInfo == null ? null : new PipelineInfoJson(pipelineInfo);
   }

   public static List<PipelineRevInfoJson> wrapPipelineRevInfo(List<PipelineRevInfo> pipelineRevInfos) {
      if (pipelineRevInfos == null) {
         return null;
      } else {
         List pipelineRevInfoJsonList = new ArrayList(pipelineRevInfos.size());
         Iterator var2 = pipelineRevInfos.iterator();

         while(var2.hasNext()) {
            PipelineRevInfo p = (PipelineRevInfo)var2.next();
            pipelineRevInfoJsonList.add(new PipelineRevInfoJson(p));
         }

         return pipelineRevInfoJsonList;
      }
   }

   public static RuleDefinitionsJson wrapRuleDefinitions(RuleDefinitions ruleDefinitions) {
      return ruleDefinitions == null ? null : new RuleDefinitionsJson(ruleDefinitions);
   }

   public static RuleDefinitions unwrapRuleDefinitions(RuleDefinitionsJson ruleDefinitionsJson) {
      return ruleDefinitionsJson == null ? null : ruleDefinitionsJson.getRuleDefinitions();
   }

   public static List<ConfigDefinitionJson> wrapConfigDefinitions(List<ConfigDefinition> configDefinitions) {
      if (configDefinitions == null) {
         return null;
      } else {
         List configDefinitionlist = new ArrayList(configDefinitions.size());
         Iterator var2 = configDefinitions.iterator();

         while(var2.hasNext()) {
            ConfigDefinition c = (ConfigDefinition)var2.next();
            configDefinitionlist.add(new ConfigDefinitionJson(c));
         }

         return configDefinitionlist;
      }
   }

   public static List<CompositeConfigDefinitionJson> wrapCompositeConfigDefinitions(List<CompositeConfigDefinition> compositeConfigDefinitions) {
      return compositeConfigDefinitions == null ? null : (List)compositeConfigDefinitions.stream().map(CompositeConfigDefinitionJson::new).collect(Collectors.toList());
   }

   public static ModelDefinitionJson wrapModelDefinition(ModelDefinition modelDefinition) {
      return modelDefinition == null ? null : new ModelDefinitionJson(modelDefinition);
   }

   public static RawSourceDefinitionJson wrapRawSourceDefinition(RawSourceDefinition rawSourceDefinition) {
      return rawSourceDefinition == null ? null : new RawSourceDefinitionJson(rawSourceDefinition);
   }

   public static ConfigGroupDefinitionJson wrapConfigGroupDefinition(ConfigGroupDefinition configGroupDefinition) {
      return configGroupDefinition == null ? null : new ConfigGroupDefinitionJson(configGroupDefinition);
   }

   public static List<StageDefinitionJson> wrapStageDefinitions(List<StageDefinition> stageDefinitions) {
      if (stageDefinitions == null) {
         return null;
      } else {
         List stageDefinitionJsonList = new ArrayList(stageDefinitions.size());
         Iterator var2 = stageDefinitions.iterator();

         while(var2.hasNext()) {
            StageDefinition s = (StageDefinition)var2.next();
            stageDefinitionJsonList.add(new StageDefinitionJson(s));
         }

         return stageDefinitionJsonList;
      }
   }

   public static List<ServiceDefinitionJson> wrapServiceDefinitions(List<ServiceDefinition> serviceDefinitions) {
      return serviceDefinitions == null ? null : (List)serviceDefinitions.stream().map(ServiceDefinitionJson::new).collect(Collectors.toCollection(ArrayList::new));
   }

   public static List<RuleIssueJson> wrapRuleIssues(List<RuleIssue> ruleIssues) {
      if (ruleIssues == null) {
         return null;
      } else {
         List ruleIssueJsonList = new ArrayList(ruleIssues.size());
         Iterator var2 = ruleIssues.iterator();

         while(var2.hasNext()) {
            RuleIssue r = (RuleIssue)var2.next();
            ruleIssueJsonList.add(new RuleIssueJson(r));
         }

         return ruleIssueJsonList;
      }
   }


   public static Map<String, List<IssueJson>> wrapIssuesMap(
           Map<String, List<Issue>> stageIssuesMapList) {
      if (stageIssuesMapList == null) {
         return null;
      } else {
         Map stageIssuesMap = new HashMap();
         Iterator var2 = stageIssuesMapList.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            stageIssuesMap.put((String)e.getKey(), wrapIssues((List)e.getValue()));
         }

         return stageIssuesMap;
      }
   }

   public static Map<String, List<Issue>> unwrapIssuesMap(
           Map<String, List<IssueJson>> Issues) {
      if (Issues == null) {
         return null;
      } else {
         Map IssuesMap = new HashMap();
         Iterator var2 = Issues.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            IssuesMap.put((String)e.getKey(), unwrapIssues((List)e.getValue()));
         }

         return IssuesMap;
      }
   }

   public static List<IssueJson> wrapIssues(List<Issue> issues) {
      if (issues == null) {
         return null;
      } else {
         List issueJsonList = new ArrayList(issues.size());
         Iterator var2 = issues.iterator();

         while(var2.hasNext()) {
            Issue r = (Issue)var2.next();
            issueJsonList.add(new IssueJson(r));
         }

         return issueJsonList;
      }
   }

   public static List<Issue> unwrapIssues(List<IssueJson> issueJsons) {
      if (issueJsons == null) {
         return null;
      } else {
         List issueList = new ArrayList(issueJsons.size());
         Iterator var2 = issueJsons.iterator();

         while(var2.hasNext()) {
            IssueJson r = (IssueJson)var2.next();
            issueList.add(r.getIssue());
         }

         return issueList;
      }
   }

   public static IssuesJson wrapIssues(Issues issues) {
      return issues == null ? null : new IssuesJson(issues);
   }

   public static Issues unwrapIssues(IssuesJson issuesJson) {
      if (issuesJson == null) {
         return null;
      } else {
         Issues issues = new Issues();
         issues.addAll(unwrapIssues(issuesJson.getPipelineIssues()));
         Iterator var2 = issuesJson.getStageIssues().entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            issues.addAll(unwrapIssues((List)e.getValue()));
         }

         return issues;
      }
   }

   public static Field unwrapField(FieldJson fieldJson) {
      return fieldJson == null ? null : fieldJson.getField();
   }

   public static FieldJson wrapField(Field field) {
      return field == null ? null : new FieldJson(field);
   }

   public static HeaderImpl unwrapHeader(HeaderJson headerJson) {
      return headerJson == null ? null : headerJson.getHeader();
   }

   public static HeaderJson wrapHeader(HeaderImpl header) {
      return header == null ? null : new HeaderJson(header);
   }

   public static RecordJson wrapRecord(Record sourceRecord) {
      return sourceRecord == null ? null : new RecordJson((RecordImpl)sourceRecord);
   }

   public static Record unwrapRecord(RecordJson sourceRecordJson) {
      return sourceRecordJson == null ? null : sourceRecordJson.getRecord();
   }

   public static List<RecordJson> wrapRecords(List<com.streamsets.pipeline.api.Record> records) {
      if (records == null) {
         return null;
      } else {
         List recordJsonList = new ArrayList(records.size());
         Iterator var2 = records.iterator();

         while(var2.hasNext()) {
            Record r = (Record)var2.next();
            recordJsonList.add(new RecordJson((RecordImpl)r));
         }

         return recordJsonList;
      }
   }

   public static List<com.streamsets.pipeline.api.Record> unwrapRecords(List<RecordJson> recordJsons) {
      if (recordJsons == null) {
         return null;
      } else {
         List recordList = new ArrayList(recordJsons.size());
         Iterator var2 = recordJsons.iterator();

         while(var2.hasNext()) {
            RecordJson r = (RecordJson)var2.next();
            recordList.add(r.getRecord());
         }

         return recordList;
      }
   }

   public static Map<String, List<RecordJson>> wrapRecordsMap(
           Map<String, List<com.streamsets.pipeline.api.Record>> recordsMap) {
      if (recordsMap == null) {
         return null;
      } else {
         Map records = new HashMap();
         Iterator var2 = recordsMap.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            records.put((String)e.getKey(), wrapRecords((List)e.getValue()));
         }

         return records;
      }
   }

   public static Map<String, List<com.streamsets.pipeline.api.Record>> unwrapRecordsMap(
           Map<String, List<RecordJson>> recordsMap) {
      if (recordsMap == null) {
         return null;
      } else {
         Map records = new HashMap();
         Iterator var2 = recordsMap.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            records.put((String)e.getKey(), unwrapRecords((List)e.getValue()));
         }

         return records;
      }
   }

   public static List<ErrorMessageJson> wrapErrorMessages(
           List<com.streamsets.pipeline.api.impl.ErrorMessage> errorMessages) {
      if (errorMessages == null) {
         return null;
      } else {
         List errorMessageJsonList = new ArrayList(errorMessages.size());
         Iterator var2 = errorMessages.iterator();

         while(var2.hasNext()) {
            ErrorMessage e = (ErrorMessage)var2.next();
            errorMessageJsonList.add(new ErrorMessageJson(e));
         }

         return errorMessageJsonList;
      }
   }

   public static List<com.streamsets.pipeline.api.impl.ErrorMessage> unwrapErrorMessages(
           List<ErrorMessageJson> errorMessageJsons) {
      if (errorMessageJsons == null) {
         return null;
      } else {
         List errorMessageList = new ArrayList(errorMessageJsons.size());
         Iterator var2 = errorMessageJsons.iterator();

         while(var2.hasNext()) {
            ErrorMessageJson e = (ErrorMessageJson)var2.next();
            errorMessageList.add(e.getErrorMessage());
         }

         return errorMessageList;
      }
   }

   public static List<com.streamsets.datacollector.runner.StageOutput> unwrapStageOutput(List<StageOutputJson> stageOutputJsons) {
      if (stageOutputJsons == null) {
         return null;
      } else {
         List stageOutputList = new ArrayList(stageOutputJsons.size());
         Iterator var2 = stageOutputJsons.iterator();

         while(var2.hasNext()) {
            StageOutputJson s = (StageOutputJson)var2.next();
            stageOutputList.add(s.getStageOutput());
         }

         return stageOutputList;
      }
   }

   public static List<StageOutputJson> wrapStageOutput(List<com.streamsets.datacollector.runner.StageOutput> stageOutputs) {
      if (stageOutputs == null) {
         return null;
      } else {
         List stageOutputList = new ArrayList(stageOutputs.size());
         Iterator var2 = stageOutputs.iterator();

         while(var2.hasNext()) {
            StageOutput s = (StageOutput)var2.next();
            stageOutputList.add(new StageOutputJson(s));
         }

         return stageOutputList;
      }
   }

   public static List<List<StageOutputJson>> wrapStageOutputLists(
           List<List<com.streamsets.datacollector.runner.StageOutput>> stageOutputs) {
      if (stageOutputs == null) {
         return null;
      } else {
         List result = new ArrayList();
         Iterator var2 = stageOutputs.iterator();

         while(var2.hasNext()) {
            List stageOutputList = (List)var2.next();
            List stageOutputJson = new ArrayList();
            Iterator var5 = stageOutputList.iterator();

            while(var5.hasNext()) {
               StageOutput s = (StageOutput)var5.next();
               stageOutputJson.add(new StageOutputJson(s));
            }

            result.add(stageOutputJson);
         }

         return result;
      }
   }

   public static PreviewPipelineOutputJson wrapPreviewPipelineOutput(PreviewPipelineOutput previewPipelineOutput) {
      return previewPipelineOutput == null ? null : new PreviewPipelineOutputJson(previewPipelineOutput);
   }

   public static PreviewOutputJson wrapPreviewOutput(PreviewOutput previewOutput) {
      return previewOutput == null ? null : new PreviewOutputJson(previewOutput);
   }

   public static PipelineDefinitionJson wrapPipelineDefinition(PipelineDefinition pipelineDefinition) {
      return pipelineDefinition == null ? null : new PipelineDefinitionJson(pipelineDefinition);
   }

   public static PipelineFragmentDefinitionJson wrapPipelineFragmentDefinition(PipelineFragmentDefinition pipelineFragmentDefinition) {
      return pipelineFragmentDefinition == null ? null : new PipelineFragmentDefinitionJson(pipelineFragmentDefinition);
   }

   public static PipelineRulesDefinitionJson wrapPipelineRulesDefinition(PipelineRulesDefinition pipelineRulesDefinition) {
      return pipelineRulesDefinition == null ? null : new PipelineRulesDefinitionJson(pipelineRulesDefinition);
   }

   public static SourceOffset unwrapSourceOffset(SourceOffsetJson sourceOffsetJson) {
      return sourceOffsetJson == null ? null : sourceOffsetJson.getSourceOffset();
   }

   public static SourceOffsetJson wrapSourceOffset(SourceOffset sourceOffset) {
      return sourceOffset == null ? null : new SourceOffsetJson(sourceOffset);
   }

   public static List<ElFunctionArgumentDefinitionJson> wrapElFunctionArgumentDefinitions(
           List<ElFunctionArgumentDefinition> elFunctionArgumentDefinition) {
      if (elFunctionArgumentDefinition == null) {
         return null;
      } else {
         List elFunctionArgumentDefinitionJsons = new ArrayList(elFunctionArgumentDefinition.size());
         Iterator var2 = elFunctionArgumentDefinition.iterator();

         while(var2.hasNext()) {
            ElFunctionArgumentDefinition e = (ElFunctionArgumentDefinition)var2.next();
            elFunctionArgumentDefinitionJsons.add(new ElFunctionArgumentDefinitionJson(e));
         }

         return elFunctionArgumentDefinitionJsons;
      }
   }

   public static List<ElFunctionDefinitionJson> wrapElFunctionDefinitions(
           List<ElFunctionDefinition> elFunctionDefinition) {
      if (elFunctionDefinition == null) {
         return null;
      } else {
         Map elFunctionDefinitionJsons = new HashMap(elFunctionDefinition.size());
         Iterator var2 = elFunctionDefinition.iterator();

         while(var2.hasNext()) {
            ElFunctionDefinition e = (ElFunctionDefinition)var2.next();
            elFunctionDefinitionJsons.put(e.getName(), new ElFunctionDefinitionJson(e));
         }

         return new ArrayList(elFunctionDefinitionJsons.values());
      }
   }

   public static Map<String, ElFunctionDefinitionJson> wrapElFunctionDefinitionsIdx(
           Map<String, ElFunctionDefinition> idx) {
      Map jsonIdx = new HashMap();
      Iterator var2 = idx.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry e = (Map.Entry)var2.next();
         jsonIdx.put((String)e.getKey(), new ElFunctionDefinitionJson((ElFunctionDefinition)e.getValue()));
      }

      return jsonIdx;
   }

   public static List<ElConstantDefinitionJson> wrapElConstantDefinitions(
           List<ElConstantDefinition> elConstantDefinition) {
      if (elConstantDefinition == null) {
         return null;
      } else {
         Map elConstantDefinitionJsons = new HashMap(elConstantDefinition.size());
         Iterator var2 = elConstantDefinition.iterator();

         while(var2.hasNext()) {
            ElConstantDefinition e = (ElConstantDefinition)var2.next();
            elConstantDefinitionJsons.put(e.getName(), new ElConstantDefinitionJson(e));
         }

         return new ArrayList(elConstantDefinitionJsons.values());
      }
   }

   public static Map<String, ElConstantDefinitionJson> wrapElConstantDefinitionsIdx(
           Map<String, ElConstantDefinition> idx) {
      Map jsonIdx = new HashMap();
      Iterator var2 = idx.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry e = (Map.Entry)var2.next();
         jsonIdx.put((String)e.getKey(), new ElConstantDefinitionJson((ElConstantDefinition)e.getValue()));
      }

      return jsonIdx;
   }

   public static Map<String, ElFunctionDefinitionJson> wrapElFunctionDefinitionsMap(
           Map<String, ElFunctionDefinition> elFunctionDefinitionMap) {
      if (elFunctionDefinitionMap == null) {
         return null;
      } else {
         Map elFunctionDefinitionJsonMap = new HashMap();
         Iterator var2 = elFunctionDefinitionMap.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            elFunctionDefinitionJsonMap.put((String)e.getKey(), new ElFunctionDefinitionJson((ElFunctionDefinition)e.getValue()));
         }

         return elFunctionDefinitionJsonMap;
      }
   }

   public static Map<String, ElConstantDefinitionJson> wrapElConstantDefinitionsMap(
           Map<String, ElConstantDefinition> elConstantDefinitionMap) {
      if (elConstantDefinitionMap == null) {
         return null;
      } else {
         Map elConstantDefinitionJsonMap = new HashMap();
         Iterator var2 = elConstantDefinitionMap.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            elConstantDefinitionJsonMap.put((String)e.getKey(), new ElConstantDefinitionJson((ElConstantDefinition)e.getValue()));
         }

         return elConstantDefinitionJsonMap;
      }
   }

   public static StatusJson wrapState(PipelineStatus status) {
      if (status == null) {
         return null;
      } else {
         switch (status) {
            case STOPPED:
               return StatusJson.STOPPED;
            case STOPPING:
               return StatusJson.STOPPING;
            case RUNNING:
               return StatusJson.RUNNING;
            case RUN_ERROR:
               return StatusJson.RUN_ERROR;
            case FINISHED:
               return StatusJson.FINISHED;
            case CONNECTING:
               return StatusJson.CONNECTING;
            case CONNECT_ERROR:
               return StatusJson.CONNECT_ERROR;
            case DISCONNECTED:
               return StatusJson.DISCONNECTED;
            case DISCONNECTING:
               return StatusJson.DISCONNECTING;
            case EDITED:
               return StatusJson.EDITED;
            case FINISHING:
               return StatusJson.FINISHING;
            case KILLED:
               return StatusJson.KILLED;
            case RUNNING_ERROR:
               return StatusJson.RUNNING_ERROR;
            case STARTING:
               return StatusJson.STARTING;
            case STARTING_ERROR:
               return StatusJson.STARTING_ERROR;
            case START_ERROR:
               return StatusJson.START_ERROR;
            case RETRY:
               return StatusJson.RETRY;
            case STOP_ERROR:
               return StatusJson.STOP_ERROR;
            case STOPPING_ERROR:
               return StatusJson.STOPPING_ERROR;
            case DELETED:
               return StatusJson.DELETED;
            default:
               throw new IllegalArgumentException("Unrecognized state" + status);
         }
      }
   }

   public static PipelineStatus unwrapState(StatusJson pipelineStatus) {
      if (pipelineStatus == null) {
         return null;
      } else {
         switch (pipelineStatus) {
            case STOPPED:
               return PipelineStatus.STOPPED;
            case STOPPING:
               return PipelineStatus.STOPPING;
            case RUNNING:
               return PipelineStatus.RUNNING;
            case RUN_ERROR:
               return PipelineStatus.RUN_ERROR;
            case FINISHED:
               return PipelineStatus.FINISHED;
            case CONNECTING:
               return PipelineStatus.CONNECTING;
            case CONNECT_ERROR:
               return PipelineStatus.CONNECT_ERROR;
            case DISCONNECTED:
               return PipelineStatus.DISCONNECTED;
            case DISCONNECTING:
               return PipelineStatus.DISCONNECTING;
            case EDITED:
               return PipelineStatus.EDITED;
            case FINISHING:
               return PipelineStatus.FINISHING;
            case KILLED:
               return PipelineStatus.KILLED;
            case RUNNING_ERROR:
               return PipelineStatus.RUNNING_ERROR;
            case STARTING:
               return PipelineStatus.STARTING;
            case START_ERROR:
               return PipelineStatus.START_ERROR;
            case STARTING_ERROR:
               return PipelineStatus.STARTING_ERROR;
            case RETRY:
               return PipelineStatus.RETRY;
            case STOP_ERROR:
               return PipelineStatus.STOP_ERROR;
            case STOPPING_ERROR:
               return PipelineStatus.STOPPING_ERROR;
            case DELETED:
               return PipelineStatus.DELETED;
            default:
               throw new IllegalArgumentException("Unrecognized state");
         }
      }
   }

   public static MetricElementJson wrapMetricElement(MetricElement metricElement) {
      if (metricElement == null) {
         return null;
      } else {
         switch (metricElement) {
            case COUNTER_COUNT:
               return MetricElementJson.COUNTER_COUNT;
            case HISTOGRAM_COUNT:
               return MetricElementJson.HISTOGRAM_COUNT;
            case HISTOGRAM_MAX:
               return MetricElementJson.HISTOGRAM_MAX;
            case HISTOGRAM_MIN:
               return MetricElementJson.HISTOGRAM_MIN;
            case HISTOGRAM_MEAN:
               return MetricElementJson.HISTOGRAM_MEAN;
            case HISTOGRAM_MEDIAN:
               return MetricElementJson.HISTOGRAM_MEDIAN;
            case HISTOGRAM_P50:
               return MetricElementJson.HISTOGRAM_P50;
            case HISTOGRAM_P75:
               return MetricElementJson.HISTOGRAM_P75;
            case HISTOGRAM_P95:
               return MetricElementJson.HISTOGRAM_P95;
            case HISTOGRAM_P98:
               return MetricElementJson.HISTOGRAM_P98;
            case HISTOGRAM_P99:
               return MetricElementJson.HISTOGRAM_P99;
            case HISTOGRAM_P999:
               return MetricElementJson.HISTOGRAM_P999;
            case HISTOGRAM_STD_DEV:
               return MetricElementJson.HISTOGRAM_STD_DEV;
            case METER_COUNT:
               return MetricElementJson.METER_COUNT;
            case METER_M1_RATE:
               return MetricElementJson.METER_M1_RATE;
            case METER_M5_RATE:
               return MetricElementJson.METER_M5_RATE;
            case METER_M15_RATE:
               return MetricElementJson.METER_M15_RATE;
            case METER_M30_RATE:
               return MetricElementJson.METER_M30_RATE;
            case METER_H1_RATE:
               return MetricElementJson.METER_H1_RATE;
            case METER_H6_RATE:
               return MetricElementJson.METER_H6_RATE;
            case METER_H12_RATE:
               return MetricElementJson.METER_H12_RATE;
            case METER_H24_RATE:
               return MetricElementJson.METER_H24_RATE;
            case METER_MEAN_RATE:
               return MetricElementJson.METER_MEAN_RATE;
            case TIMER_COUNT:
               return MetricElementJson.TIMER_COUNT;
            case TIMER_MAX:
               return MetricElementJson.TIMER_MAX;
            case TIMER_MIN:
               return MetricElementJson.TIMER_MIN;
            case TIMER_MEAN:
               return MetricElementJson.TIMER_MEAN;
            case TIMER_P50:
               return MetricElementJson.TIMER_P50;
            case TIMER_P75:
               return MetricElementJson.TIMER_P75;
            case TIMER_P95:
               return MetricElementJson.TIMER_P95;
            case TIMER_P98:
               return MetricElementJson.TIMER_P98;
            case TIMER_P99:
               return MetricElementJson.TIMER_P99;
            case TIMER_P999:
               return MetricElementJson.TIMER_P999;
            case TIMER_STD_DEV:
               return MetricElementJson.TIMER_STD_DEV;
            case TIMER_M1_RATE:
               return MetricElementJson.TIMER_M1_RATE;
            case TIMER_M5_RATE:
               return MetricElementJson.TIMER_M5_RATE;
            case TIMER_M15_RATE:
               return MetricElementJson.TIMER_M15_RATE;
            case TIMER_MEAN_RATE:
               return MetricElementJson.TIMER_MEAN_RATE;
            case CURRENT_BATCH_AGE:
               return MetricElementJson.CURRENT_BATCH_AGE;
            case TIME_IN_CURRENT_STAGE:
               return MetricElementJson.TIME_IN_CURRENT_STAGE;
            case TIME_OF_LAST_RECEIVED_RECORD:
               return MetricElementJson.TIME_OF_LAST_RECEIVED_RECORD;
            case LAST_BATCH_INPUT_RECORDS_COUNT:
               return MetricElementJson.LAST_BATCH_INPUT_RECORDS_COUNT;
            case LAST_BATCH_OUTPUT_RECORDS_COUNT:
               return MetricElementJson.LAST_BATCH_OUTPUT_RECORDS_COUNT;
            case LAST_BATCH_ERROR_RECORDS_COUNT:
               return MetricElementJson.LAST_BATCH_ERROR_RECORDS_COUNT;
            case LAST_BATCH_ERROR_MESSAGES_COUNT:
               return MetricElementJson.LAST_BATCH_ERROR_MESSAGES_COUNT;
            default:
               throw new IllegalArgumentException("Unrecognized metric element");
         }
      }
   }

   public static MetricElement unwrapMetricElement(MetricElementJson metricElementJson) {
      if (metricElementJson == null) {
         return null;
      } else {
         switch (metricElementJson) {
            case COUNTER_COUNT:
               return MetricElement.COUNTER_COUNT;
            case HISTOGRAM_COUNT:
               return MetricElement.HISTOGRAM_COUNT;
            case HISTOGRAM_MAX:
               return MetricElement.HISTOGRAM_MAX;
            case HISTOGRAM_MIN:
               return MetricElement.HISTOGRAM_MIN;
            case HISTOGRAM_MEAN:
               return MetricElement.HISTOGRAM_MEAN;
            case HISTOGRAM_MEDIAN:
               return MetricElement.HISTOGRAM_MEDIAN;
            case HISTOGRAM_P50:
               return MetricElement.HISTOGRAM_P50;
            case HISTOGRAM_P75:
               return MetricElement.HISTOGRAM_P75;
            case HISTOGRAM_P95:
               return MetricElement.HISTOGRAM_P95;
            case HISTOGRAM_P98:
               return MetricElement.HISTOGRAM_P98;
            case HISTOGRAM_P99:
               return MetricElement.HISTOGRAM_P99;
            case HISTOGRAM_P999:
               return MetricElement.HISTOGRAM_P999;
            case HISTOGRAM_STD_DEV:
               return MetricElement.HISTOGRAM_STD_DEV;
            case METER_COUNT:
               return MetricElement.METER_COUNT;
            case METER_M1_RATE:
               return MetricElement.METER_M1_RATE;
            case METER_M5_RATE:
               return MetricElement.METER_M5_RATE;
            case METER_M15_RATE:
               return MetricElement.METER_M15_RATE;
            case METER_M30_RATE:
               return MetricElement.METER_M30_RATE;
            case METER_H1_RATE:
               return MetricElement.METER_H1_RATE;
            case METER_H6_RATE:
               return MetricElement.METER_H6_RATE;
            case METER_H12_RATE:
               return MetricElement.METER_H12_RATE;
            case METER_H24_RATE:
               return MetricElement.METER_H24_RATE;
            case METER_MEAN_RATE:
               return MetricElement.METER_MEAN_RATE;
            case TIMER_COUNT:
               return MetricElement.TIMER_COUNT;
            case TIMER_MAX:
               return MetricElement.TIMER_MAX;
            case TIMER_MIN:
               return MetricElement.TIMER_MIN;
            case TIMER_MEAN:
               return MetricElement.TIMER_MEAN;
            case TIMER_P50:
               return MetricElement.TIMER_P50;
            case TIMER_P75:
               return MetricElement.TIMER_P75;
            case TIMER_P95:
               return MetricElement.TIMER_P95;
            case TIMER_P98:
               return MetricElement.TIMER_P98;
            case TIMER_P99:
               return MetricElement.TIMER_P99;
            case TIMER_P999:
               return MetricElement.TIMER_P999;
            case TIMER_STD_DEV:
               return MetricElement.TIMER_STD_DEV;
            case TIMER_M1_RATE:
               return MetricElement.TIMER_M1_RATE;
            case TIMER_M5_RATE:
               return MetricElement.TIMER_M5_RATE;
            case TIMER_M15_RATE:
               return MetricElement.TIMER_M15_RATE;
            case TIMER_MEAN_RATE:
               return MetricElement.TIMER_MEAN_RATE;
            case CURRENT_BATCH_AGE:
               return MetricElement.CURRENT_BATCH_AGE;
            case TIME_IN_CURRENT_STAGE:
               return MetricElement.TIME_IN_CURRENT_STAGE;
            case TIME_OF_LAST_RECEIVED_RECORD:
               return MetricElement.TIME_OF_LAST_RECEIVED_RECORD;
            case LAST_BATCH_INPUT_RECORDS_COUNT:
               return MetricElement.LAST_BATCH_INPUT_RECORDS_COUNT;
            case LAST_BATCH_OUTPUT_RECORDS_COUNT:
               return MetricElement.LAST_BATCH_OUTPUT_RECORDS_COUNT;
            case LAST_BATCH_ERROR_RECORDS_COUNT:
               return MetricElement.LAST_BATCH_ERROR_RECORDS_COUNT;
            case LAST_BATCH_ERROR_MESSAGES_COUNT:
               return MetricElement.LAST_BATCH_ERROR_MESSAGES_COUNT;
            default:
               throw new IllegalArgumentException("Unrecognized metric element");
         }
      }
   }

   public static MetricTypeJson wrapMetricType(MetricType metricType) {
      if (metricType == null) {
         return null;
      } else {
         switch (metricType) {
            case GAUGE:
               return MetricTypeJson.GAUGE;
            case HISTOGRAM:
               return MetricTypeJson.HISTOGRAM;
            case TIMER:
               return MetricTypeJson.TIMER;
            case COUNTER:
               return MetricTypeJson.COUNTER;
            case METER:
               return MetricTypeJson.METER;
            default:
               throw new IllegalArgumentException("Unrecognized metric type");
         }
      }
   }

   public static MetricType unwrapMetricType(MetricTypeJson metricType) {
      if (metricType == null) {
         return null;
      } else {
         switch (metricType) {
            case GAUGE:
               return MetricType.GAUGE;
            case HISTOGRAM:
               return MetricType.HISTOGRAM;
            case TIMER:
               return MetricType.TIMER;
            case COUNTER:
               return MetricType.COUNTER;
            case METER:
               return MetricType.METER;
            default:
               throw new IllegalArgumentException("Unrecognized metric type");
         }
      }
   }

   public static ThresholdTypeJson wrapThresholdType(ThresholdType thresholdType) {
      if (thresholdType == null) {
         return null;
      } else {
         switch (thresholdType) {
            case COUNT:
               return ThresholdTypeJson.COUNT;
            case PERCENTAGE:
               return ThresholdTypeJson.PERCENTAGE;
            default:
               throw new IllegalArgumentException("Unrecognized metric type");
         }
      }
   }

   public static ThresholdType unwrapThresholdType(ThresholdTypeJson thresholdTypeJson) {
      if (thresholdTypeJson == null) {
         return null;
      } else {
         switch (thresholdTypeJson) {
            case COUNT:
               return ThresholdType.COUNT;
            case PERCENTAGE:
               return ThresholdType.PERCENTAGE;
            default:
               throw new IllegalArgumentException("Unrecognized metric type");
         }
      }
   }

   public static ModelTypeJson wrapModelType(ModelType modelType) {
      if (modelType == null) {
         return null;
      } else {
         switch (modelType) {
            case LIST_BEAN:
               return ModelTypeJson.LIST_BEAN;
            case FIELD_SELECTOR_MULTI_VALUE:
               return ModelTypeJson.FIELD_SELECTOR_MULTI_VALUE;
            case FIELD_SELECTOR:
               return ModelTypeJson.FIELD_SELECTOR;
            case PREDICATE:
               return ModelTypeJson.PREDICATE;
            case VALUE_CHOOSER:
               return ModelTypeJson.VALUE_CHOOSER;
            case MULTI_VALUE_CHOOSER:
               return ModelTypeJson.MULTI_VALUE_CHOOSER;
            default:
               throw new IllegalArgumentException("Unrecognized model type");
         }
      }
   }

   public static ModelType unwrapModelType(ModelTypeJson modelTypeJson) {
      if (modelTypeJson == null) {
         return null;
      } else {
         switch (modelTypeJson) {
            case LIST_BEAN:
               return ModelType.LIST_BEAN;
            case FIELD_SELECTOR_MULTI_VALUE:
               return ModelType.FIELD_SELECTOR_MULTI_VALUE;
            case FIELD_SELECTOR:
               return ModelType.FIELD_SELECTOR;
            case PREDICATE:
               return ModelType.PREDICATE;
            case VALUE_CHOOSER:
               return ModelType.VALUE_CHOOSER;
            case MULTI_VALUE_CHOOSER:
               return ModelType.MULTI_VALUE_CHOOSER;
            default:
               throw new IllegalArgumentException("Unrecognized model type");
         }
      }
   }

   public static StageTypeJson wrapStageType(StageType stageType) {
      if (stageType == null) {
         return null;
      } else {
         switch (stageType) {
            case TARGET:
               return StageTypeJson.TARGET;
            case SOURCE:
               return StageTypeJson.SOURCE;
            case EXECUTOR:
               return StageTypeJson.EXECUTOR;
            case PROCESSOR:
               return StageTypeJson.PROCESSOR;
            default:
               throw new IllegalArgumentException("Unrecognized model type");
         }
      }
   }

   public static StageType unwrapStageType(StageTypeJson stageTypeJson) {
      if (stageTypeJson == null) {
         return null;
      } else {
         switch (stageTypeJson) {
            case TARGET:
               return StageType.TARGET;
            case SOURCE:
               return StageType.SOURCE;
            case EXECUTOR:
               return StageType.EXECUTOR;
            case PROCESSOR:
               return StageType.PROCESSOR;
            default:
               throw new IllegalArgumentException("Unrecognized model type");
         }
      }
   }

   public static CallbackInfoJson wrapCallbackInfo(CallbackInfo callbackInfo) {
      return callbackInfo == null ? null : new CallbackInfoJson(callbackInfo);
   }

   public static ExecutionModeJson wrapExecutionMode(ExecutionMode executionMode) {
      if (executionMode == null) {
         return null;
      } else {
         switch (executionMode) {
            case CLUSTER_BATCH:
               return ExecutionModeJson.CLUSTER_BATCH;
            case CLUSTER_YARN_STREAMING:
               return ExecutionModeJson.CLUSTER_YARN_STREAMING;
            case STANDALONE:
               return ExecutionModeJson.STANDALONE;
            case SLAVE:
               return ExecutionModeJson.SLAVE;
            case EDGE:
               return ExecutionModeJson.EDGE;
            case EMR_BATCH:
               return ExecutionModeJson.EMR_BATCH;
            case BATCH:
               return ExecutionModeJson.BATCH;
            case STREAMING:
               return ExecutionModeJson.STREAMING;
            case SNOWPARK:
               return ExecutionModeJson.SNOWPARK;
            default:
               throw new IllegalArgumentException("Unrecognized execution mode: " + executionMode);
         }
      }
   }

   public static ExecutionMode unwrapExecutionMode(ExecutionModeJson executionModeJson) {
      if (executionModeJson == null) {
         return null;
      } else {
         switch (executionModeJson) {
            case CLUSTER:
               return ExecutionMode.CLUSTER;
            case CLUSTER_BATCH:
               return ExecutionMode.CLUSTER_BATCH;
            case CLUSTER_YARN_STREAMING:
               return ExecutionMode.CLUSTER_YARN_STREAMING;
            case STANDALONE:
               return ExecutionMode.STANDALONE;
            case SLAVE:
               return ExecutionMode.SLAVE;
            case EDGE:
               return ExecutionMode.EDGE;
            case EMR_BATCH:
               return ExecutionMode.EMR_BATCH;
            case BATCH:
               return ExecutionMode.BATCH;
            case STREAMING:
               return ExecutionMode.STREAMING;
            case SNOWPARK:
               return ExecutionMode.SNOWPARK;
            default:
               throw new IllegalArgumentException("Unrecognized execution mode: " + executionModeJson);
         }
      }
   }

   public static List<AlertInfoJson> wrapAlertInfoList(List<AlertInfo> alertInfoList) {
      if (alertInfoList == null) {
         return null;
      } else {
         List alertInfoJsonList = new ArrayList();
         Iterator var2 = alertInfoList.iterator();

         while(var2.hasNext()) {
            AlertInfo alertInfo = (AlertInfo)var2.next();
            alertInfoJsonList.add(new AlertInfoJson(alertInfo));
         }

         return alertInfoJsonList;
      }
   }

   public static List<SampledRecordJson> wrapSampledRecords(List<SampledRecord> sampledRecords) {
      if (sampledRecords == null) {
         return null;
      } else {
         List recordJsonList = new ArrayList(sampledRecords.size());
         Iterator var2 = sampledRecords.iterator();

         while(var2.hasNext()) {
            SampledRecord sampledRecord = (SampledRecord)var2.next();
            recordJsonList.add(new SampledRecordJson(sampledRecord));
         }

         return recordJsonList;
      }
   }

   public static List<SupportBundleContentDefinitionJson> wrapSupportBundleDefinitions(Collection<BundleContentGeneratorDefinition> definitions) {
      List json = new ArrayList(definitions.size());
      Iterator var2 = definitions.iterator();

      while(var2.hasNext()) {
         BundleContentGeneratorDefinition def = (BundleContentGeneratorDefinition)var2.next();
         json.add(new SupportBundleContentDefinitionJson(def));
      }

      return json;
   }

   public static List<ServiceDependencyDefinitionJson> wrapServiceDependencyDefinitions(List<ServiceDependencyDefinition> services) {
      return (List)services.stream().map(ServiceDependencyDefinitionJson::new).collect(Collectors.toList());
   }

   public static List<ServiceConfigurationJson> wrapServiceConfiguration(List<ServiceConfiguration> services) {
      return null == services ? null : (List)services.stream().map(ServiceConfigurationJson::new).collect(Collectors.toList());
   }

   public static List<ServiceConfiguration> unwrapServiceConfiguration(List<ServiceConfigurationJson> services) {
      return services == null ? null : (List)services.stream().map(ServiceConfigurationJson::getServiceConfiguration).collect(Collectors.toList());
   }

   public static List<String> wrapHideStage(List<HideStage.Type> hideStage) {
      return hideStage == null ? null : hideStage.stream().map(Enum::name).collect(Collectors.toList());
   }

   public static List<AntennaDoctorMessageJson> wrapAntennaDoctorMessages(List<AntennaDoctorMessage> messages) {
      return messages == null ? null : (List)messages.stream().map(AntennaDoctorMessageJson::new).collect(Collectors.toList());
   }

   public static List<AntennaDoctorMessage> unwrapAntennaDoctorMessages(List<AntennaDoctorMessageJson> messages) {
      return messages == null ? null : (List)messages.stream().map((m) -> {
         return new AntennaDoctorMessage(m.getSummary(), m.getDescription());
      }).collect(Collectors.toList());
   }

   public static ConnectionConfigurationJson wrapConnectionConfiguration(ConnectionConfiguration connectionConfiguration) {
      return connectionConfiguration == null ? null : new ConnectionConfigurationJson(connectionConfiguration);
   }

   public static ConnectionConfiguration unwrapConnectionConfiguration(ConnectionConfigurationJson connectionConfigurationJson) {
      return connectionConfigurationJson == null ? null : connectionConfigurationJson.getConnectionConfiguration();
   }
}
