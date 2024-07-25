package com.streamsets.datacollector.validation;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineGroups;
import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.datacollector.config.ServiceDependencyDefinition;
import com.streamsets.datacollector.config.SparkClusterType;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.configupgrade.PipelineConfigurationUpgrader;
import com.streamsets.datacollector.creation.PipelineBean;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.ServiceBean;
import com.streamsets.datacollector.creation.StageBean;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineConfigurationValidator extends PipelineFragmentConfigurationValidator {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineConfigurationValidator.class);
   public static final String KAITAI_PROCESSOR_STAGE_NAME = "com_streamsets_pipeline_stage_processor_kaitai_KaitaiStructDProcessor";
   public static final String DATA_FORMAT_SERVICE_CLASS = "com.streamsets.pipeline.api.service.dataformats.DataFormatParserService";
   private final Configuration dataCollectorConfiguration;
   private final RuntimeInfo runtimeInfo;
   private PipelineConfiguration pipelineConfiguration;
   private PipelineBean pipelineBean;

   public PipelineConfigurationValidator(Builder builder) {
      super((new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(builder.stageLibrary).setBuildInfo(builder.buildInfo).setName(builder.name).setPipelineFragmentConfiguration(builder.pipelineConfiguration).setUser(builder.user).setConnections(builder.connections));
      this.pipelineConfiguration = builder.pipelineConfiguration;
      this.dataCollectorConfiguration = builder.dataCollectorConfiguration;
      this.runtimeInfo = builder.runtimeInfo;
   }

   public PipelineConfiguration validate() {
      Preconditions.checkState(!this.validated, "Already validated");
      this.validated = true;
      LOG.trace("Pipeline '{}' starting validation", this.name);
      if (this.runtimeInfo != null) {
         this.validatePipelineExecutionMode(this.runtimeInfo.getProductName());
      }

      this.resolveLibraryAliases();
      this.canPreview = this.upgradePipeline();
      if (this.canPreview) {
         this.canPreview = this.addPipelineMissingConfigs();
         this.canPreview &= this.sortStages(false);
         if (CollectionUtils.isNotEmpty(this.pipelineConfiguration.getFragments())) {
            this.canPreview &= this.sortStages(true);
         }

         this.canPreview &= this.checkIfPipelineIsEmpty();
         this.canPreview &= this.loadAndValidatePipelineConfig();
         this.canPreview &= this.validateStageConfiguration();
         this.canPreview &= this.validatePipelineLanes();
         this.canPreview &= this.validateEventAndDataLanesDoNotCross();
         this.canPreview &= this.validateErrorStage();
         this.canPreview &= this.validateTestOriginStage();
         this.canPreview &= this.validateStatsAggregatorStage();
         this.canPreview &= this.validatePipelineLifecycleEvents();
         this.canPreview &= this.validateStagesExecutionMode(this.pipelineConfiguration);
         this.canPreview &= this.validateBisectability(this.pipelineConfiguration);
         this.canPreview &= this.validateCommitTriggerStage(this.pipelineConfiguration);
         this.canPreview &= this.validateKaitaiStructPipelines(this.pipelineConfiguration);
         if (!this.issues.hasIssues() && this.shouldValidateOpenStreams()) {
            this.canPreview &= this.checkForDisconnectedDataFlows();
         }

         this.canPreview &= this.prioritizeStages();
         this.upgradeBadRecordsHandlingStage(this.pipelineConfiguration);
         this.upgradeStatsAggregatorStage(this.pipelineConfiguration);
         this.propagateRuntimeConfiguration();
      }

      if (LOG.isTraceEnabled() && this.issues.hasIssues()) {
         Iterator var1 = this.issues.getPipelineIssues().iterator();

         Issue issue;
         while(var1.hasNext()) {
            issue = (Issue)var1.next();
            LOG.trace("Pipeline '{}', {}", this.name, issue);
         }

         var1 = this.issues.getIssues().iterator();

         while(var1.hasNext()) {
            issue = (Issue)var1.next();
            LOG.trace("Pipeline '{}', {}", this.name, issue);
         }
      }

      LOG.debug("Pipeline '{}' validation. valid={}, canPreview={}, issuesCount={}", new Object[]{this.name, !this.issues.hasIssues(), this.canPreview, this.issues.getIssueCount()});
      this.pipelineConfiguration.setValidation(this);
      return this.pipelineConfiguration;
   }

   private boolean validateKaitaiStructPipelines(PipelineConfiguration pipelineConfiguration) {
      boolean canPreview = true;
      List<StageConfiguration> stages = new LinkedList(pipelineConfiguration.getStages());
      List<StageConfiguration> kaitaiStages = (List)stages.stream().filter((s) -> {
         return s.getStageName().equalsIgnoreCase("com_streamsets_pipeline_stage_processor_kaitai_KaitaiStructDProcessor");
      }).collect(Collectors.toList());
      Set kaitaiInputLanes = (Set)kaitaiStages.stream().flatMap((s) -> {
         return s.getInputLanes().stream();
      }).collect(Collectors.toSet());
      List origin = (List)stages.stream().filter((s) -> {
         Stream var10000 = s.getOutputLanes().stream();
         Objects.requireNonNull(kaitaiInputLanes);
         return var10000.anyMatch(kaitaiInputLanes::contains);
      }).collect(Collectors.toList());
      Iterator var7 = origin.iterator();

      while(true) {
         while(var7.hasNext()) {
            StageConfiguration kaitaiOrigin = (StageConfiguration)var7.next();
            if (!this.checkConfigBinary(kaitaiOrigin, "conf.dataFormat") && !this.checkConfigBinary(kaitaiOrigin, "gcsOriginConfig.dataFormat")) {
               Iterator var9 = kaitaiOrigin.getServices().iterator();

               while(var9.hasNext()) {
                  ServiceConfiguration serviceConfiguration = (ServiceConfiguration)var9.next();
                  if (serviceConfiguration.getService().getName().equalsIgnoreCase("com.streamsets.pipeline.api.service.dataformats.DataFormatParserService") && Objects.nonNull(serviceConfiguration.getConfig("dataFormat")) && !serviceConfiguration.getConfig("dataFormat").getValue().equals("BINARY")) {
                     this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0600, kaitaiOrigin.getInstanceName()));
                     canPreview = false;
                  }
               }
            } else {
               this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0600, kaitaiOrigin.getInstanceName()));
               canPreview = false;
            }
         }

         return canPreview;
      }
   }

   boolean checkConfigBinary(StageConfiguration origin, String configName) {
      return Objects.nonNull(origin.getConfig(configName)) && Objects.nonNull(origin.getConfig(configName).getValue()) && !origin.getConfig(configName).getValue().equals("BINARY");
   }

   private boolean checkForDisconnectedDataFlows() {
      List<StageConfiguration> stages = new LinkedList(this.pipelineConfiguration.getStages());
      StageConfiguration firstStage = (StageConfiguration)stages.remove(0);
      Set activeLanes = new HashSet();
      activeLanes.addAll(firstStage.getInputLanes());
      activeLanes.addAll(firstStage.getOutputAndEventLanes());

      HashSet newActiveLanes;
      for(Set processedLanes = new HashSet(activeLanes); !activeLanes.isEmpty(); activeLanes = newActiveLanes) {
         newActiveLanes = new HashSet();
         List toBeRemoved = new LinkedList();
         Iterator var7 = stages.iterator();

         while(var7.hasNext()) {
            StageConfiguration stageConf = (StageConfiguration)var7.next();
            Set lanes = (Set)Stream.of(stageConf.getInputLanes(), stageConf.getOutputAndEventLanes()).flatMap(Collection::stream).collect(Collectors.toSet());
            if (!Sets.intersection(activeLanes, lanes).isEmpty()) {
               toBeRemoved.add(stageConf);
               Set newLanes = Sets.difference(lanes, processedLanes).immutableCopy();
               processedLanes.addAll(newLanes);
               newActiveLanes.addAll(newLanes);
            }
         }

         stages.removeAll(toBeRemoved);
      }

      if (!stages.isEmpty()) {
         this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0002, stages.stream().map(StageConfiguration::getInstanceName).collect(Collectors.toList())));
         return false;
      } else {
         return true;
      }
   }

   protected void resolveLibraryAliases() {
      super.resolveLibraryAliases();
      List stageConfigurations = new ArrayList();
      if (this.pipelineConfiguration.getStatsAggregatorStage() != null) {
         stageConfigurations.add(this.pipelineConfiguration.getStatsAggregatorStage());
      }

      if (this.pipelineConfiguration.getErrorStage() != null) {
         stageConfigurations.add(this.pipelineConfiguration.getErrorStage());
      }

      stageConfigurations.addAll(this.pipelineConfiguration.getStartEventStages());
      stageConfigurations.addAll(this.pipelineConfiguration.getStopEventStages());
      ValidationUtil.resolveLibraryAliases(this.stageLibrary, stageConfigurations);
   }

   @VisibleForTesting
   PipelineConfigurationUpgrader getUpgrader() {
      return PipelineConfigurationUpgrader.get();
   }

   private boolean upgradePipeline() {
      List upgradeIssues = new ArrayList();
      PipelineConfiguration pConf = this.getUpgrader().upgradeIfNecessary(this.stageLibrary, this.buildInfo, this.pipelineConfiguration, upgradeIssues);
      if (pConf != null) {
         this.pipelineConfiguration = pConf;
      }

      this.issues.addAll(upgradeIssues);
      return upgradeIssues.isEmpty();
   }

   private boolean addPipelineMissingConfigs() {
      Iterator var1 = this.stageLibrary.getPipeline().getConfigDefinitions().iterator();

      while(var1.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var1.next();
         String configName = configDef.getName();
         Config config = this.pipelineConfiguration.getConfiguration(configName);
         if (config == null) {
            Object defaultValue = configDef.getDefaultValue();
            LOG.warn("Pipeline missing configuration '{}', adding with '{}' as default", configName, defaultValue);
            config = new Config(configName, defaultValue);
            this.pipelineConfiguration.addConfiguration(config);
         }
      }

      this.addMissingConfigs();
      if (this.pipelineConfiguration.getErrorStage() != null) {
         ValidationUtil.addMissingConfigsToStage(this.stageLibrary, this.pipelineConfiguration.getErrorStage());
      }

      if (this.pipelineConfiguration.getStatsAggregatorStage() != null) {
         ValidationUtil.addMissingConfigsToStage(this.stageLibrary, this.pipelineConfiguration.getStatsAggregatorStage());
      }

      var1 = this.pipelineConfiguration.getStartEventStages().iterator();

      StageConfiguration stageConfiguration;
      while(var1.hasNext()) {
         stageConfiguration = (StageConfiguration)var1.next();
         ValidationUtil.addMissingConfigsToStage(this.stageLibrary, stageConfiguration);
      }

      var1 = this.pipelineConfiguration.getStopEventStages().iterator();

      while(var1.hasNext()) {
         stageConfiguration = (StageConfiguration)var1.next();
         ValidationUtil.addMissingConfigsToStage(this.stageLibrary, stageConfiguration);
      }

      if (this.pipelineConfiguration.getTestOriginStage() != null) {
         ValidationUtil.addMissingConfigsToStage(this.stageLibrary, this.pipelineConfiguration.getTestOriginStage());
      }

      return true;
   }

   private void validatePipelineExecutionMode(String engineName) {
      boolean isValid = true;
      List errors = new ArrayList();
      ExecutionMode pipelineExecutionMode = PipelineBeanCreator.get().getExecutionMode(this.pipelineConfiguration, errors);
      if (engineName != null && pipelineExecutionMode != null) {
         switch (pipelineExecutionMode) {
            case CLUSTER:
            case CLUSTER_BATCH:
            case CLUSTER_YARN_STREAMING:
            case EMR_BATCH:
            case STANDALONE:
               if (!engineName.equals(Engines.DATACOLLECTOR.getLabel())) {
                  isValid = false;
               }
               break;
            case BATCH:
            case STREAMING:
               if (!engineName.equals(Engines.TRANSFORMER.getLabel())) {
                  isValid = false;
               }
               break;
            default:
               LOG.debug("Pipeline execution mode '{}' validation for current engine '{}' skipped.", pipelineExecutionMode.getLabel(), engineName);
         }

         if (!isValid) {
            throw new RuntimeException("Pipeline execution mode '" + pipelineExecutionMode.getLabel() + "' is not valid for the current engine '" + engineName + "'.");
         } else {
            LOG.debug("Pipeline execution mode '{}' validated for current engine '{}'.", pipelineExecutionMode.getLabel(), engineName);
            this.issues.addAll(errors);
         }
      } else {
         LOG.debug("Pipeline execution mode validation for current engine skipped due to unknown engine or pipelineexecution mode.");
      }
   }

   private boolean validateStagesExecutionMode(PipelineConfiguration pipelineConf) {
      boolean canPreview = true;
      List errors = new ArrayList();
      ExecutionMode pipelineExecutionMode = PipelineBeanCreator.get().getExecutionMode(pipelineConf, errors);
      if (errors.isEmpty()) {
         StageConfiguration errorStage = pipelineConf.getErrorStage();
         if (errorStage != null) {
            canPreview &= this.validateStageExecutionMode(errorStage, pipelineExecutionMode, errors, PipelineGroups.BAD_RECORDS.name(), "badRecordsHandling");
         }

         StageConfiguration statsStage = pipelineConf.getStatsAggregatorStage();
         if (statsStage != null) {
            canPreview &= this.validateStageExecutionMode(statsStage, pipelineExecutionMode, errors, PipelineGroups.STATS.name(), "statsAggregatorStage");
         }

         Iterator var7 = pipelineConf.getStages().iterator();

         label31:
         while(true) {
            StageConfiguration stageConf;
            do {
               if (!var7.hasNext()) {
                  break label31;
               }

               stageConf = (StageConfiguration)var7.next();
               canPreview &= this.validateStageExecutionMode(stageConf, pipelineExecutionMode, errors, null, null);
            } while(!pipelineExecutionMode.equals(ExecutionMode.BATCH) && !pipelineExecutionMode.equals(ExecutionMode.STREAMING));

            SparkClusterType clusterType = PipelineBeanCreator.get().getClusterType(pipelineConf, errors);
            canPreview &= this.validateStageLibraryClusterType(stageConf, clusterType, errors, null, null);
         }
      } else {
         canPreview = false;
      }

      this.issues.addAll(errors);
      return canPreview;
   }

   public boolean validateBisectability(PipelineConfiguration pipelineConf) {
      boolean canPreview = true;
      if (pipelineConf.getConfiguration("advancedErrorHandling") != null && (Boolean)pipelineConf.getConfiguration("advancedErrorHandling").getValue()) {
         Iterator var3 = pipelineConf.getStages().iterator();

         while(var3.hasNext()) {
            StageConfiguration stageConf = (StageConfiguration)var3.next();
            StageDefinition stageDef = this.stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
            if (this.isOrigin(stageDef) && !stageDef.isBisectable()) {
               this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0074, stageConf.getInstanceName(), stageDef.getClassName()));
               canPreview = false;
            }
         }
      }

      return canPreview;
   }

   private boolean isOrigin(StageDefinition stageDef) {
      return stageDef.getType() == StageType.SOURCE;
   }

   private boolean loadAndValidatePipelineConfig() {
      List errors = new ArrayList();
      this.pipelineBean = PipelineBeanCreator.get().create(false, this.stageLibrary, this.pipelineConfiguration, null, this.user, this.connections, errors);
      StageConfiguration pipelineConfs = PipelineBeanCreator.getPipelineConfAsStageConf(this.pipelineConfiguration);
      IssueCreator issueCreator = IssueCreator.getPipeline();
      Iterator var4 = PipelineBeanCreator.PIPELINE_DEFINITION.getConfigDefinitions().iterator();

      while(var4.hasNext()) {
         ConfigDefinition confDef = (ConfigDefinition)var4.next();
         Config config = pipelineConfs.getConfig(confDef.getName());
         if (!confDef.getGroup().equals(PipelineGroups.BAD_RECORDS.name()) && confDef.isRequired() && (config == null || ValidationUtil.isNullOrEmpty(confDef, config))) {
            ValidationUtil.validateRequiredField(confDef, pipelineConfs, issueCreator, errors);
         }

         if (confDef.getType() == Type.NUMBER && !ValidationUtil.isNullOrEmpty(confDef, config)) {
            ValidationUtil.validatedNumberConfig(config, confDef, pipelineConfs, issueCreator, errors);
         }
      }

      if (this.pipelineConfiguration.getTitle() != null && this.pipelineConfiguration.getTitle().isEmpty()) {
         this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0093));
      }

      if (this.dataCollectorConfiguration != null && this.runtimeInfo != null && this.pipelineBean != null) {
         ValidationUtil.validateClusterConfigs(this.pipelineBean, this.dataCollectorConfiguration, this.runtimeInfo, issueCreator, errors);
         ValidationUtil.validateCloudEngineConfigs(this.pipelineBean, this.dataCollectorConfiguration, this.runtimeInfo, issueCreator, errors);
      }

      this.issues.addAll(errors);
      return errors.isEmpty();
   }

   @VisibleForTesting
   boolean validateErrorStage() {
      boolean preview = true;
      StageConfiguration errorStage = this.pipelineConfiguration.getErrorStage();
      if (errorStage != null) {
         IssueCreator errorStageCreator = IssueCreator.getStage(errorStage.getInstanceName());
         preview = this.validateStageConfiguration(false, errorStage, true, errorStageCreator);
      }

      return preview;
   }

   @VisibleForTesting
   boolean validateStatsAggregatorStage() {
      boolean preview = true;
      StageConfiguration statsAggregatorStage = this.pipelineConfiguration.getStatsAggregatorStage();
      if (statsAggregatorStage != null) {
         IssueCreator errorStageCreator = IssueCreator.getStage(statsAggregatorStage.getInstanceName());
         preview = this.validateStageConfiguration(false, statsAggregatorStage, true, errorStageCreator);
      }

      return preview;
   }

   private boolean validatePipelineLifecycleEvents() {
      boolean preview = true;
      List localIssues = new ArrayList();
      ExecutionMode pipelineExecutionMode = PipelineBeanCreator.get().getExecutionMode(this.pipelineConfiguration, localIssues);
      this.issues.addAll(localIssues);
      preview &= this.validatePipelineLifecycleEventStages(this.pipelineConfiguration.getStartEventStages(), pipelineExecutionMode);
      preview &= this.validatePipelineLifecycleEventStages(this.pipelineConfiguration.getStopEventStages(), pipelineExecutionMode);
      return preview;
   }

   private boolean validatePipelineLifecycleEventStages(List eventStages, ExecutionMode executionMode) {
      if (eventStages == null) {
         this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0105, "Definition can't be null"));
         return false;
      } else if (eventStages.size() > 1) {
         this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0105, "Only one event stage is allowed"));
         return false;
      } else if (eventStages.size() == 1) {
         if (executionMode != ExecutionMode.STANDALONE && !"com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget".equals(((StageConfiguration)eventStages.get(0)).getStageName())) {
            this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0106, executionMode));
            return false;
         } else {
            IssueCreator errorStageCreator = IssueCreator.getStage(((StageConfiguration)eventStages.get(0)).getInstanceName());
            return this.validateStageConfiguration(false, (StageConfiguration)eventStages.get(0), true, errorStageCreator);
         }
      } else {
         return true;
      }
   }

   private void upgradeBadRecordsHandlingStage(PipelineConfiguration pipelineFragmentConfiguration) {
      this.upgradeSpecialStage(pipelineFragmentConfiguration, "badRecordsHandling", pipelineFragmentConfiguration.getErrorStage());
   }

   private void upgradeStatsAggregatorStage(PipelineConfiguration pipelineFragmentConfiguration) {
      this.upgradeSpecialStage(pipelineFragmentConfiguration, "statsAggregatorStage", pipelineFragmentConfiguration.getStatsAggregatorStage());
   }

   private void upgradeSpecialStage(PipelineConfiguration pipelineConfiguration, String label, StageConfiguration stageConfig) {
      Config config = pipelineConfiguration.getConfiguration(label);
      String stageName = stageConfig == null ? "" : getStageDefQualifiedName(stageConfig.getLibrary(), stageConfig.getStageName(), String.valueOf(stageConfig.getStageVersion()));
      if (config != null && config.getValue() != null && !config.getValue().equals(stageName)) {
         pipelineConfiguration.getConfiguration().remove(config);
         pipelineConfiguration.getConfiguration().add(new Config(label, stageName));
      }

   }

   private void propagateRuntimeConfiguration() {
      // If pipeline wasn't loaded or there if there are no stages, there is nothing to propagate
      if(pipelineBean == null || pipelineBean.getPipelineStageBeans() == null) {
         return;
      }

      for(StageBean stageBean : pipelineBean.getPipelineStageBeans().getStages()) {
         for(ServiceDependencyDefinition serviceDependency: stageBean.getDefinition().getServices()) {

            ServiceBean stageService = stageBean.getService(serviceDependency.getServiceClass());
            if (stageService == null){
               continue;
            }
            ServiceConfiguration serviceConfiguration = stageService.getConf();
            List<Config> configs = serviceConfiguration.getConfiguration();

            // Simply remove all RUNTIME configs
            configs.removeAll(
                    serviceDependency.getConfiguration().keySet().stream()
                            .map(serviceConfiguration::getConfig)
                            .collect(Collectors.toList())
            );

            // And insert them with the stage-instance-constant values
            serviceDependency.getConfiguration().forEach((key, value) -> configs.add(new Config(key, value)));

            // And overwrite the new state
            serviceConfiguration.setConfig(configs);
         }
      }
   }

   public static class Builder {
      private StageLibraryTask stageLibrary;
      private BuildInfo buildInfo;
      private String name;
      private PipelineConfiguration pipelineConfiguration;
      private Configuration dataCollectorConfiguration = null;
      private RuntimeInfo runtimeInfo = null;
      private String user;
      private Map connections;

      public Builder setStageLibraryTask(StageLibraryTask stageLibrary) {
         this.stageLibrary = stageLibrary;
         return this;
      }

      public Builder setBuildInfo(BuildInfo buildInfo) {
         this.buildInfo = buildInfo;
         return this;
      }

      public Builder setName(String name) {
         this.name = name;
         return this;
      }

      public Builder setPipelineConfiguration(PipelineConfiguration pipelineConfiguration) {
         this.pipelineConfiguration = pipelineConfiguration;
         return this;
      }

      public Builder setDataCollectorConfiguration(Configuration dataCollectorConfiguration) {
         this.dataCollectorConfiguration = dataCollectorConfiguration;
         return this;
      }

      public Builder setRuntimeInfo(RuntimeInfo runtimeInfo) {
         this.runtimeInfo = runtimeInfo;
         return this;
      }

      public Builder setUser(String user) {
         this.user = user;
         return this;
      }

      public Builder setConnections(Map connections) {
         this.connections = connections;
         return this;
      }

      public PipelineConfigurationValidator build() {
         Preconditions.checkState(this.stageLibrary != null, "stageLibrary cannot be NULL");
         Preconditions.checkState(this.name != null, "name cannot be NULL");
         Preconditions.checkState(this.pipelineConfiguration != null, "pipelineConfiguration cannot be NULL");
         return new PipelineConfigurationValidator(this);
      }
   }
}
