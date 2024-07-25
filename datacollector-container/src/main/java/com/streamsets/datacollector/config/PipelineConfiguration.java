package com.streamsets.datacollector.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.restapi.bean.StageConfigurationJson;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import com.streamsets.pipeline.api.Config;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PipelineConfiguration extends PipelineFragmentConfiguration {
   private StageConfiguration errorStage;
   private StageConfiguration statsAggregatorStage;
   private List<StageConfiguration> startEventStages;
   private List<StageConfiguration> stopEventStages;

   public PipelineConfiguration(
           int schemaVersion,
           int version,
           String pipelineId,
           UUID uuid,
           String title,
           String description,
           List<Config> configuration,
           Map<String, Object> uiInfo,
           List<StageConfiguration> stages,
           StageConfiguration errorStage,
           StageConfiguration statsAggregatorStage,
           List<StageConfiguration> startEventStages,
           List<StageConfiguration> stopEventStages
   ) {
      this(
              schemaVersion,
              version,
              pipelineId,
              uuid,
              title,
              description,
              configuration,
              uiInfo,
              null,
              stages,
              errorStage,
              statsAggregatorStage,
              startEventStages,
              stopEventStages,
              null
      );
   }

   @SuppressWarnings("unchecked")
   public PipelineConfiguration(
           int schemaVersion,
           int version,
           String pipelineId,
           UUID uuid,
           String title,
           String description,
           List<Config> configuration,
           Map<String, Object> uiInfo,
           List<PipelineFragmentConfiguration> fragments,
           List<StageConfiguration> stages,
           StageConfiguration errorStage,
           StageConfiguration statsAggregatorStage,
           List<StageConfiguration> startEventStages,
           List<StageConfiguration> stopEventStages,
           StageConfiguration testOriginStage
   ) {
            super(uuid, version, schemaVersion, title, pipelineId, null, description, fragments, stages, uiInfo, configuration, testOriginStage);
      this.errorStage = errorStage;
      this.statsAggregatorStage = statsAggregatorStage;
      this.startEventStages = startEventStages != null ? startEventStages : Collections.emptyList();
      this.stopEventStages = stopEventStages != null ? stopEventStages : Collections.emptyList();
   }

   public void setErrorStage(StageConfiguration errorStage) {
      this.errorStage = errorStage;
   }

   public void setStatsAggregatorStage(StageConfiguration statsAggregatorStage) {
      this.statsAggregatorStage = statsAggregatorStage;
   }

   public StageConfiguration getErrorStage() {
      return this.errorStage;
   }

   public StageConfiguration getStatsAggregatorStage() {
      return this.statsAggregatorStage;
   }

   public List<StageConfiguration> getStartEventStages() {
      return this.startEventStages;
   }

   public void setStartEventStages(List<StageConfiguration> startEventStages) {
      this.startEventStages = startEventStages;
   }

   public List<StageConfiguration> getStopEventStages() {
      return this.stopEventStages;
   }

   public void setStopEventStages(List<StageConfiguration> stopEventStages) {
      this.stopEventStages = stopEventStages;
   }

   public void setValidation(PipelineConfigurationValidator validation) {
      this.issues = validation.getIssues();
      this.previewable = validation.canPreview();
   }

   @JsonIgnore
   @VisibleForTesting
   public PipelineConfiguration createWithNewConfig(Config replacement) {
      List newConfigurations = new ArrayList();
      Iterator var3 = this.getConfiguration().iterator();

      while(var3.hasNext()) {
         Config candidate = (Config)var3.next();
         if (replacement.getName().equals(candidate.getName())) {
            newConfigurations.add(replacement);
         } else {
            newConfigurations.add(candidate);
         }
      }

      return new PipelineConfiguration(this.schemaVersion, this.version, this.pipelineId, this.uuid, this.title, this.description, newConfigurations, this.uiInfo, this.fragments, this.stages, this.errorStage, this.statsAggregatorStage, this.startEventStages, this.stopEventStages, this.testOriginStage);
   }

   public Map<String, Config> getConfigurationAsMap() {
      return this.getConfiguration().stream().collect(Collectors.toMap(Config::getName, Function.identity(), (oldConfig, newConfig) -> {
         return newConfig;
      }));
   }
}
