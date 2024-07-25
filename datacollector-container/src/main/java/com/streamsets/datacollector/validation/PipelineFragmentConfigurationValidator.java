package com.streamsets.datacollector.validation;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.SparkClusterType;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.configupgrade.FragmentConfigurationUpgrader;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.ElUtil;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;
import org.jparsec.internal.util.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineFragmentConfigurationValidator {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineFragmentConfigurationValidator.class);
   static final String TO_ERROR_NULL_TARGET = "com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget";
   protected final StageLibraryTask stageLibrary;
   protected final String name;
   private PipelineFragmentConfiguration pipelineFragmentConfiguration;
   protected final String user;
   protected final Map connections;
   protected final Issues issues;
   private final List openLanes;
   boolean validated;
   protected boolean canPreview;
   protected final Map constants;
   private boolean isPipelineFragment = false;
   protected final BuildInfo buildInfo;

   public PipelineFragmentConfigurationValidator(Builder builder) {
      this.stageLibrary = builder.stageLibrary;
      this.buildInfo = builder.buildInfo;
      this.name = builder.name;
      this.pipelineFragmentConfiguration = builder.pipelineFragmentConfiguration;
      this.user = builder.user;
      this.connections = builder.connections;
      this.issues = new Issues();
      this.openLanes = new ArrayList();
      this.constants = ElUtil.getConstants(this.pipelineFragmentConfiguration.getConfiguration());
   }

   boolean sortStages(boolean sortOriginalStages) {
      boolean ok = true;
      ArrayList original;
      if (sortOriginalStages) {
         original = new ArrayList(this.pipelineFragmentConfiguration.getOriginalStages());
      } else {
         original = new ArrayList(this.pipelineFragmentConfiguration.getStages());
      }

      List sorted = new ArrayList();
      Set producedOutputs = new HashSet();

      while(ok && !original.isEmpty()) {
         int prior = sorted.size();
         Iterator it = original.iterator();

         while(it.hasNext()) {
            StageConfiguration stage = (StageConfiguration)it.next();
            if (producedOutputs.containsAll(stage.getInputLanes())) {
               producedOutputs.addAll(stage.getOutputAndEventLanes());
               it.remove();
               sorted.add(stage);
            }
         }

         if (prior == sorted.size()) {
            List names = new ArrayList(original.size());
            Iterator var9 = original.iterator();

            while(var9.hasNext()) {
               StageConfiguration stage = (StageConfiguration)var9.next();
               names.add(stage.getInstanceName());
            }

            this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0002, names));
            ok = false;
         }
      }

      sorted.addAll(original);
      if (sortOriginalStages) {
         this.pipelineFragmentConfiguration.setOriginalStages(sorted);
      } else {
         this.pipelineFragmentConfiguration.setStages(sorted);
      }

      return ok;
   }

   public PipelineFragmentConfiguration validate() {
      Preconditions.checkState(!this.validated, "Already validated");
      this.isPipelineFragment = true;
      this.validated = true;
      LOG.trace("Pipeline '{}' starting validation", this.name);
      this.resolveLibraryAliases();
      this.canPreview = this.upgradePipelineFragment() && this.addPipelineFragmentMissingConfigs();
      this.canPreview &= this.sortStages(false);
      if (CollectionUtils.isNotEmpty(this.pipelineFragmentConfiguration.getFragments())) {
         this.canPreview &= this.sortStages(true);
      }

      this.canPreview &= this.checkIfPipelineIsEmpty();
      this.canPreview &= this.loadAndValidatePipelineFragmentConfig();
      this.canPreview &= this.validateStageConfiguration();
      this.canPreview &= this.validatePipelineLanes();
      this.canPreview &= this.validateTestOriginStage();
      this.canPreview &= this.validateEventAndDataLanesDoNotCross();
      this.canPreview &= this.validateStagesExecutionMode(this.pipelineFragmentConfiguration);
      this.canPreview &= this.validateCommitTriggerStage(this.pipelineFragmentConfiguration);
      this.canPreview &= this.prioritizeStages();
      this.canPreview &= !isStreamflake();
      if (LOG.isTraceEnabled() && this.issues.hasIssues()) {
         Iterator var1 = this.issues.getPipelineIssues().iterator();

         Issue issue;
         while(var1.hasNext()) {
            issue = (Issue)var1.next();
            LOG.trace("Pipeline Fragment '{}', {}", this.name, issue);
         }

         var1 = this.issues.getIssues().iterator();

         while(var1.hasNext()) {
            issue = (Issue)var1.next();
            LOG.trace("Pipeline Fragment '{}', {}", this.name, issue);
         }
      }

      LOG.debug("Pipeline Fragment '{}' validation. valid={}, canPreview={}, issuesCount={}", new Object[]{this.name, !this.issues.hasIssues(), this.canPreview, this.issues.getIssueCount()});
      this.pipelineFragmentConfiguration.setValidation(this);
      return this.pipelineFragmentConfiguration;
   }

   public boolean prioritizeStages() {
      if (this.pipelineFragmentConfiguration.getStages().isEmpty()) {
         LOG.warn("Unable to prioritize stages in pipeline <{} - {} - {} - {} - {}>. Pipeline is empty.", new Object[]{this.pipelineFragmentConfiguration.getPipelineId(), this.pipelineFragmentConfiguration.getFragmentInstanceId(), this.pipelineFragmentConfiguration.getVersion(), this.pipelineFragmentConfiguration.getTitle(), this.pipelineFragmentConfiguration.getDescription()});
         return true;
      } else {
         Map graph = new LinkedHashMap();
         this.pipelineFragmentConfiguration.getStages().forEach((stagex) -> {
            if (stagex.getInputLanes() != null) {
               stagex.getInputLanes().forEach((lane) -> {
                  graph.computeIfAbsent(lane, (key) -> {
                     return new ArrayList();
                  });
                  ((List)graph.get(lane)).add(stagex);
               });
            }

         });
         Optional origin = Optional.ofNullable(null);
         Iterator var3 = this.pipelineFragmentConfiguration.getStages().iterator();

         while(var3.hasNext()) {
            StageConfiguration stage = (StageConfiguration)var3.next();
            if (stage.getUiInfo() != null && stage.getUiInfo().get("stageType") != null && stage.getUiInfo().get("stageType").equals("SOURCE")) {
               if (origin.isPresent()) {
                  LOG.warn("Unable to prioritize stages in pipeline <{} - {} - {} - {} - {}>. Pipeline has more than one origin.", new Object[]{this.pipelineFragmentConfiguration.getPipelineId(), this.pipelineFragmentConfiguration.getFragmentInstanceId(), this.pipelineFragmentConfiguration.getVersion(), this.pipelineFragmentConfiguration.getTitle(), this.pipelineFragmentConfiguration.getDescription()});
                  return true;
               }

               origin = Optional.of(stage);
            }
         }

         if (!origin.isPresent()) {
            LOG.warn("Unable to prioritize stages in pipeline <{} - {} - {} - {} - {}>. Pipeline has no origin.", new Object[]{this.pipelineFragmentConfiguration.getPipelineId(), this.pipelineFragmentConfiguration.getFragmentInstanceId(), this.pipelineFragmentConfiguration.getVersion(), this.pipelineFragmentConfiguration.getTitle(), this.pipelineFragmentConfiguration.getDescription()});
            return true;
         } else {
            HashSet dataStages = new LinkedHashSet();
            HashSet eventStages = new LinkedHashSet();
            dataStages.add((StageConfiguration)origin.get());
            if (((StageConfiguration)origin.get()).getOutputLanes() != null) {
               ((StageConfiguration)origin.get()).getOutputLanes().forEach((lane) -> {
                  List<StageConfiguration> dataStagesList = (List)graph.get(lane);
                  if (dataStagesList != null) {
                     dataStagesList.forEach((dataStage) -> {
                        this.traverseStage(graph, dataStages, dataStage);
                     });
                  }

               });
            }

            if (((StageConfiguration)origin.get()).getEventLanes() != null) {
               ((StageConfiguration)origin.get()).getEventLanes().forEach((lane) -> {
                  List<StageConfiguration> eventStagesList = (List)graph.get(lane);
                  if (eventStagesList != null) {
                     eventStagesList.forEach((eventStage) -> {
                        this.traverseStage(graph, eventStages, eventStage);
                     });
                  }

               });
            }

            this.pipelineFragmentConfiguration.getStages().forEach((stagex) -> {
               if (!dataStages.contains(stagex) && !eventStages.contains(stagex)) {
                  if (stagex.isInEventPath()) {
                     this.traverseStage(graph, eventStages, stagex);
                  } else {
                     this.traverseStage(graph, dataStages, stagex);
                  }
               }

            });
            Iterator var5 = dataStages.iterator();

            StageConfiguration stage;
            do {
               if (!var5.hasNext()) {
                  var5 = eventStages.iterator();

                  do {
                     if (!var5.hasNext()) {
                        HashSet<StageConfiguration> newDataStages = new LinkedHashSet();
                        HashSet<StageConfiguration> newEventStages = new LinkedHashSet();
                        this.pipelineFragmentConfiguration.getStages().forEach((stagex) -> {
                           if (dataStages.contains(stagex)) {
                              newDataStages.add(stagex);
                           } else {
                              newEventStages.add(stagex);
                           }

                        });
                        this.pipelineFragmentConfiguration.getStages().clear();
                        newDataStages.forEach((stagex) -> {
                           this.pipelineFragmentConfiguration.getStages().add(stagex);
                        });
                        newEventStages.forEach((stagex) -> {
                           this.pipelineFragmentConfiguration.getStages().add(stagex);
                        });
                        return true;
                     }

                     stage = (StageConfiguration)var5.next();
                  } while(stage.isInEventPath());

                  LOG.warn("Unable to prioritize stages in pipeline <{} - {} - {} - {} - {}>. Pipeline contains data stages in event path.", new Object[]{this.pipelineFragmentConfiguration.getPipelineId(), this.pipelineFragmentConfiguration.getFragmentInstanceId(), this.pipelineFragmentConfiguration.getVersion(), this.pipelineFragmentConfiguration.getTitle(), this.pipelineFragmentConfiguration.getDescription()});
                  return true;
               }

               stage = (StageConfiguration)var5.next();
            } while(!stage.isInEventPath());

            LOG.warn("Unable to prioritize stages in pipeline <{} - {} - {} - {} - {}>. Pipeline contains event stages in output path.", new Object[]{this.pipelineFragmentConfiguration.getPipelineId(), this.pipelineFragmentConfiguration.getFragmentInstanceId(), this.pipelineFragmentConfiguration.getVersion(), this.pipelineFragmentConfiguration.getTitle(), this.pipelineFragmentConfiguration.getDescription()});
            return true;
         }
      }
   }

   private void traverseStage(Map graph, HashSet stages, StageConfiguration stage) {
      if (!stages.contains(stage)) {
         stages.add(stage);
         if (stage.getOutputLanes() != null) {
            stage.getOutputLanes().forEach((lane) -> {
               List<StageConfiguration> dataStagesList = (List)graph.get(lane);
               if (dataStagesList != null) {
                  dataStagesList.forEach((dataStage) -> {
                     this.traverseStage(graph, stages, dataStage);
                  });
               }

            });
         }

         if (stage.getEventLanes() != null) {
            stage.getEventLanes().forEach((lane) -> {
               List<StageConfiguration> eventStagesList = (List)graph.get(lane);
               if (eventStagesList != null) {
                  eventStagesList.forEach((eventStage) -> {
                     this.traverseStage(graph, stages, eventStage);
                  });
               }

            });
         }

      }
   }

   protected void resolveLibraryAliases() {
      ValidationUtil.resolveLibraryAliases(this.stageLibrary, this.pipelineFragmentConfiguration.getStages());
   }

   FragmentConfigurationUpgrader getFragmentUpgrader() {
      return FragmentConfigurationUpgrader.get();
   }

   private boolean upgradePipelineFragment() {
      List upgradeIssues = new ArrayList();
      PipelineFragmentConfiguration fConf = this.getFragmentUpgrader().upgradeIfNecessary(this.stageLibrary, this.buildInfo, this.pipelineFragmentConfiguration, upgradeIssues);
      if (fConf != null) {
         this.pipelineFragmentConfiguration = fConf;
      }

      this.issues.addAll(upgradeIssues);
      return upgradeIssues.isEmpty();
   }

   private boolean addPipelineFragmentMissingConfigs() {
      Iterator var1 = this.stageLibrary.getPipelineFragment().getConfigDefinitions().iterator();

      while(var1.hasNext()) {
         ConfigDefinition configDef = (ConfigDefinition)var1.next();
         String configName = configDef.getName();
         Config config = this.pipelineFragmentConfiguration.getConfiguration(configName);
         if (config == null) {
            Object defaultValue = configDef.getDefaultValue();
            LOG.warn("Pipeline missing configuration '{}', adding with '{}' as default", configName, defaultValue);
            config = new Config(configName, defaultValue);
            this.pipelineFragmentConfiguration.addConfiguration(config);
         }
      }

      this.addMissingConfigs();
      return true;
   }

   protected void addMissingConfigs() {
      Iterator var1 = this.pipelineFragmentConfiguration.getStages().iterator();

      while(var1.hasNext()) {
         StageConfiguration stageConf = (StageConfiguration)var1.next();
         ValidationUtil.addMissingConfigsToStage(this.stageLibrary, stageConf);
      }

   }

   boolean validateStageExecutionMode(StageConfiguration stageConf, ExecutionMode executionMode, List issues, String configGroup, String configName) {
      if (executionMode == ExecutionMode.SNOWPARK) {
         return true;
      } else {
         boolean canPreview = true;
         IssueCreator issueCreator = IssueCreator.getStage(stageConf.getInstanceName());
         StageDefinition stageDef = this.stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
         if (stageDef != null) {
            if (!stageDef.getExecutionModes().contains(executionMode)) {
               canPreview = false;
               if (configGroup != null && configName != null) {
                  issues.add(IssueCreator.getPipeline().create(configGroup, configName, ValidationError.VALIDATION_0071, stageDef.getLabel(), stageDef.getLibraryLabel(), executionMode.getLabel(), stageDef.getExecutionModes().stream().map(ExecutionMode::getLabel).collect(Collectors.joining(", "))));
               } else {
                  issues.add(issueCreator.create(ValidationError.VALIDATION_0071, stageDef.getLabel(), stageDef.getLibraryLabel(), executionMode.getLabel(), stageDef.getExecutionModes().stream().map(ExecutionMode::getLabel).collect(Collectors.joining(", "))));
               }
            }
         } else {
            canPreview = false;
         }

         return canPreview;
      }
   }

   private boolean validateStagesExecutionMode(PipelineFragmentConfiguration pipelineConf) {
      boolean canPreview = true;
      List errors = new ArrayList();
      ExecutionMode pipelineExecutionMode = PipelineBeanCreator.get().getExecutionMode(pipelineConf, errors);
      StageConfiguration stageConf;
      if (errors.isEmpty()) {
         for(Iterator var5 = pipelineConf.getStages().iterator(); var5.hasNext(); canPreview &= this.validateStageExecutionMode(stageConf, pipelineExecutionMode, errors, null, null)) {
            stageConf = (StageConfiguration)var5.next();
         }
      } else {
         canPreview = false;
      }

      this.issues.addAll(errors);
      return canPreview;
   }

   boolean validateStageLibraryClusterType(StageConfiguration stageConf, SparkClusterType clusterType, List issues, String configGroup, String configName) {
      boolean canPreview = true;
      IssueCreator issueCreator = IssueCreator.getStage(stageConf.getInstanceName());
      StageLibraryDefinition stageLibraryDef = this.stageLibrary.getStageLibraryDefinition(stageConf.getLibrary());
      StageDefinition stageDef = this.stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
      if (stageDef != null && stageLibraryDef != null) {
         if (stageLibraryDef.getClusterTypes() != null && !stageLibraryDef.getClusterTypes().contains(clusterType)) {
            canPreview = false;
            if (configGroup != null && configName != null) {
               issues.add(IssueCreator.getPipeline().create(configGroup, configName, ValidationError.VALIDATION_0300, stageDef.getLabel(), stageDef.getLibraryLabel(), clusterType.getLabel(), Strings.join(", ", stageLibraryDef.getClusterTypes().stream().map(SparkClusterType::getLabel).toArray())));
            } else {
               issues.add(issueCreator.create(ValidationError.VALIDATION_0300, stageDef.getLabel(), stageDef.getLibraryLabel(), clusterType.getLabel(), Strings.join(", ", stageLibraryDef.getClusterTypes().stream().map(SparkClusterType::getLabel).toArray())));
            }
         }
      } else if (stageDef == null) {
         canPreview = false;
      }

      return canPreview;
   }

   private boolean loadAndValidatePipelineFragmentConfig() {
      List errors = new ArrayList();
      StageConfiguration errorStageInstance = PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-basic-lib", "com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget", "errorStageInstance", "Error Stage");
      if (errorStageInstance != null) {
         errorStageInstance.setOutputLanes(ImmutableList.of(errorStageInstance.getInstanceName() + "OutputLane1"));
      }

      PipelineConfiguration pipelineConfiguration = new PipelineConfiguration(6, 42, this.pipelineFragmentConfiguration.getPipelineId(), this.pipelineFragmentConfiguration.getUuid(), this.pipelineFragmentConfiguration.getTitle(), this.pipelineFragmentConfiguration.getDescription(), new ArrayList(this.pipelineFragmentConfiguration.getConfiguration()), Collections.emptyMap(), null, this.pipelineFragmentConfiguration.getStages(), errorStageInstance, null, Collections.emptyList(), Collections.emptyList(), null);
      PipelineBeanCreator.get().create(false, this.stageLibrary, pipelineConfiguration, null, this.user, this.connections, errors);
      if (this.pipelineFragmentConfiguration.getTitle() != null && this.pipelineFragmentConfiguration.getTitle().isEmpty()) {
         this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0093));
      }

      this.issues.addAll(errors);
      return errors.isEmpty();
   }

   public boolean canPreview() {
      Preconditions.checkState(this.validated, "validate() has not been called");
      return this.canPreview;
   }

   public Issues getIssues() {
      Preconditions.checkState(this.validated, "validate() has not been called");
      return this.issues;
   }

   public List getOpenLanes() {
      Preconditions.checkState(this.validated, "validate() has not been called");
      return this.openLanes;
   }

   boolean checkIfPipelineIsEmpty() {
      boolean preview = true;
      if (this.pipelineFragmentConfiguration.getStages().isEmpty()) {
         this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0001));
         preview = false;
      }

      return preview;
   }

   @VisibleForTesting
   boolean validateStageConfiguration() {
      boolean preview = true;
      Set stageNames = new HashSet();
      boolean shouldBeSource = true;

      for(Iterator var4 = this.pipelineFragmentConfiguration.getStages().iterator(); var4.hasNext(); shouldBeSource = false) {
         StageConfiguration stageConf = (StageConfiguration)var4.next();
         if (stageNames.contains(stageConf.getInstanceName())) {
            this.issues.add(IssueCreator.getStage(stageConf.getInstanceName()).create(stageConf.getInstanceName(), ValidationError.VALIDATION_0005));
            preview = false;
         }

         preview &= this.validateStageConfiguration(shouldBeSource, stageConf, false, IssueCreator.getStage(stageConf.getInstanceName()));
         stageNames.add(stageConf.getInstanceName());
      }

      return preview;
   }

   protected boolean validateStageConfiguration(boolean shouldBeSource, StageConfiguration stageConf, boolean noInputAndEventLanes, IssueCreator issueCreator) {
      List errors = new ArrayList();
      boolean preview = ValidationUtil.validateStageConfiguration(this.stageLibrary, shouldBeSource, stageConf, noInputAndEventLanes, issueCreator, this.isPipelineFragment, this.constants, errors);
      this.issues.addAll(errors);
      return preview;
   }

   @VisibleForTesting
   boolean validatePipelineLanes() {
      boolean preview = true;
      List stagesConf = this.pipelineFragmentConfiguration.getStages();
      if (CollectionUtils.isNotEmpty(this.pipelineFragmentConfiguration.getFragments())) {
         stagesConf = this.pipelineFragmentConfiguration.getOriginalStages();
      }

      for(int i = 0; i < stagesConf.size(); ++i) {
         StageConfiguration stageConf = (StageConfiguration)stagesConf.get(i);
         Set openOutputs = new LinkedHashSet(stageConf.getOutputLanes());
         Set openEvents = new LinkedHashSet(stageConf.getEventLanes());

         for(int j = i + 1; j < stagesConf.size(); ++j) {
            StageConfiguration downStreamStageConf = (StageConfiguration)stagesConf.get(j);
            Set duplicateOutputs = Sets.intersection(new HashSet(stageConf.getOutputLanes()), new HashSet(downStreamStageConf.getOutputLanes()));
            Set duplicateEvents = Sets.intersection(new HashSet(stageConf.getEventLanes()), new HashSet(downStreamStageConf.getEventLanes()));
            if (!duplicateOutputs.isEmpty()) {
               this.issues.add(IssueCreator.getPipeline().create(downStreamStageConf.getInstanceName(), ValidationError.VALIDATION_0010, duplicateOutputs, stageConf.getInstanceName()));
               preview = false;
            }

            if (!duplicateEvents.isEmpty()) {
               this.issues.add(IssueCreator.getPipeline().create(downStreamStageConf.getInstanceName(), ValidationError.VALIDATION_0010, duplicateEvents, stageConf.getInstanceName()));
               preview = false;
            }

            Set sharedLanes = Sets.intersection(new HashSet(stageConf.getOutputLanes()), new HashSet(downStreamStageConf.getInputLanes()));
            if (sharedLanes.size() > 1 && !PipelineFragmentConfiguration.isFragmentStage(stageConf)) {
               this.issues.add(IssueCreator.getPipeline().create(downStreamStageConf.getInstanceName(), ValidationError.VALIDATION_0039, stageConf.getInstanceName(), downStreamStageConf.getInstanceName()));
               preview = false;
            }

            openOutputs.removeAll(downStreamStageConf.getInputLanes());
            openEvents.removeAll(downStreamStageConf.getInputLanes());
         }

         if (this.shouldValidateOpenStreams()) {
            Issue issue;
            if (!openOutputs.isEmpty() && !this.isPipelineFragment) {
               this.openLanes.addAll(openOutputs);
               issue = IssueCreator.getStage(stageConf.getInstanceName()).create(ValidationError.VALIDATION_0011);
               issue.setAdditionalInfo("openStreams", openOutputs);
               this.issues.add(issue);
            }

            if (!openEvents.isEmpty() && !this.isPipelineFragment) {
               this.openLanes.addAll(openEvents);
               issue = IssueCreator.getStage(stageConf.getInstanceName()).create(ValidationError.VALIDATION_0104);
               issue.setAdditionalInfo("openStreams", openEvents);
               this.issues.add(issue);
            }
         }
      }

      return preview;
   }

   protected boolean shouldValidateOpenStreams() {
      return true;
   }

   @VisibleForTesting
   boolean validateEventAndDataLanesDoNotCross() {
      List stagesConf = this.pipelineFragmentConfiguration.getStages();
      if (stagesConf.size() < 1) {
         return true;
      } else {
         Set eventLanes = new HashSet(((StageConfiguration)stagesConf.get(0)).getEventLanes());
         Set dataLanes = new HashSet(((StageConfiguration)stagesConf.get(0)).getOutputLanes());

         for(int i = 1; i < stagesConf.size(); ++i) {
            StageConfiguration stageConf = (StageConfiguration)stagesConf.get(i);
            boolean isEventStage = false;
            boolean isDataStage = false;
            Iterator var8 = stageConf.getInputLanes().iterator();

            while(var8.hasNext()) {
               String inputStage = (String)var8.next();
               if (eventLanes.contains(inputStage)) {
                  isEventStage = true;
               }

               if (dataLanes.contains(inputStage)) {
                  isDataStage = true;
               }
            }

            if (isEventStage && isDataStage) {
               this.issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0103, stageConf.getInstanceName()));
               return false;
            }

            if (isEventStage) {
               eventLanes.addAll(stageConf.getOutputLanes());
            } else {
               dataLanes.addAll(stageConf.getOutputLanes());
            }

            stageConf.setInEventPath(isEventStage);
            eventLanes.addAll(stageConf.getEventLanes());
         }

         return true;
      }
   }

   boolean validateCommitTriggerStage(PipelineFragmentConfiguration pipelineFragmentConfiguration) {
      boolean valid = true;
      StageConfiguration target = null;
      int offsetCommitTriggerCount = 0;
      Iterator var5 = pipelineFragmentConfiguration.getStages().iterator();

      while(var5.hasNext()) {
         StageConfiguration stageConf = (StageConfiguration)var5.next();
         StageDefinition stageDefinition = this.stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
         if (stageDefinition != null) {
            if (stageDefinition.getType() == StageType.TARGET && stageDefinition.isOffsetCommitTrigger()) {
               target = stageConf;
               ++offsetCommitTriggerCount;
            }
         } else {
            valid = false;
         }
      }

      if (offsetCommitTriggerCount == 1) {
         Config deliveryGuarantee = pipelineFragmentConfiguration.getConfiguration("deliveryGuarantee");
         Object value = deliveryGuarantee.getValue();
         if (!DeliveryGuarantee.AT_LEAST_ONCE.name().equals(String.valueOf(value))) {
            IssueCreator issueCreator = IssueCreator.getStage(target.getInstanceName());
            this.issues.add(issueCreator.create(ValidationError.VALIDATION_0092, DeliveryGuarantee.AT_LEAST_ONCE));
         }
      } else if (offsetCommitTriggerCount > 1) {
         IssueCreator issueCreator = IssueCreator.getPipeline();
         this.issues.add(issueCreator.create(ValidationError.VALIDATION_0091));
      }

      return valid;
   }

   public static String getStageDefQualifiedName(String library, String stageName, String stageVersion) {
      return library + "::" + stageName + "::" + stageVersion;
   }

   public static String[] getSpecialStageDefQualifiedNameParts(String stageQualifiedName) {
      return stageQualifiedName.split("::");
   }

   boolean validateTestOriginStage() {
      boolean preview = true;
      StageConfiguration testOriginStage = this.pipelineFragmentConfiguration.getTestOriginStage();
      if (testOriginStage != null) {
         IssueCreator errorStageCreator = IssueCreator.getStage(testOriginStage.getInstanceName());
         List errors = new ArrayList();
         preview = ValidationUtil.validateStageConfiguration(this.stageLibrary, true, testOriginStage, true, errorStageCreator, this.isPipelineFragment, this.constants, errors);
         this.issues.addAll(errors);
      }

      return preview;
   }

   public static boolean isStreamflake() {
      return RuntimeModule.getProductName().equalsIgnoreCase("streamflake");
   }

   public static class Builder {
      private StageLibraryTask stageLibrary;
      private BuildInfo buildInfo;
      private String name;
      private PipelineFragmentConfiguration pipelineFragmentConfiguration;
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

      public Builder setPipelineFragmentConfiguration(PipelineFragmentConfiguration pipelineFragmentConfiguration) {
         this.pipelineFragmentConfiguration = pipelineFragmentConfiguration;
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

      public PipelineFragmentConfigurationValidator build() {
         Preconditions.checkState(this.stageLibrary != null, "stageLibrary cannot be NULL");
         Preconditions.checkState(this.name != null, "name cannot be NULL");
         Preconditions.checkState(this.pipelineFragmentConfiguration != null, "pipelineFragmentConfiguration cannot be NULL");
         return new PipelineFragmentConfigurationValidator(this);
      }
   }
}
