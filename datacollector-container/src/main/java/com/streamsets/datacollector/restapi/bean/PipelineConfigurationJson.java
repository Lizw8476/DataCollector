package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PipelineConfigurationJson implements Serializable {
   private final PipelineConfiguration pipelineConfiguration;

   public PipelineConfigurationJson(
           @JsonProperty("schemaVersion") int schemaVersion,
           @JsonProperty("version") int version,
           @JsonProperty("pipelineId") String pipelineId,
           @JsonProperty("title") String title,
           @JsonProperty("description") String description,
           @JsonProperty("uuid") UUID uuid,
           @JsonProperty("configuration") List<ConfigConfigurationJson> configuration,
           @JsonProperty("uiInfo") Map<String, Object> uiInfo,
           @JsonProperty("fragments") List<PipelineFragmentConfigurationJson> fragments,
           @JsonProperty("stages") List<StageConfigurationJson> stages,
           @JsonProperty("errorStage") StageConfigurationJson errorStage,
           @JsonProperty("info") PipelineInfoJson pipelineInfo,
           @JsonProperty("metadata") Map<String, Object> metadata,
           @JsonProperty("statsAggregatorStage") StageConfigurationJson statsAggregatorStage,
           @JsonProperty("startEventStages") List<StageConfigurationJson> startEventStages,
           @JsonProperty("stopEventStages") List<StageConfigurationJson> stopEventStages,
           @JsonProperty("testOriginStage") StageConfigurationJson testOriginStage) {
      version = version == 0 ? 1 : version;
      this.pipelineConfiguration = new PipelineConfiguration(schemaVersion, version, pipelineId, uuid, title, description, BeanHelper.unwrapConfigConfiguration(configuration), uiInfo, BeanHelper.unwrapPipelineFragementConfigurations(fragments), BeanHelper.unwrapStageConfigurations(stages), BeanHelper.unwrapStageConfiguration(errorStage), BeanHelper.unwrapStageConfiguration(statsAggregatorStage), BeanHelper.unwrapStageConfigurations(startEventStages), BeanHelper.unwrapStageConfigurations(stopEventStages), BeanHelper.unwrapStageConfiguration(testOriginStage));
      this.pipelineConfiguration.setPipelineInfo(BeanHelper.unwrapPipelineInfo(pipelineInfo));
      this.pipelineConfiguration.setMetadata(metadata);
   }

   public PipelineConfigurationJson(PipelineConfiguration pipelineConfiguration) {
      Utils.checkNotNull(pipelineConfiguration, "pipelineConfiguration");
      this.pipelineConfiguration = pipelineConfiguration;
   }

   public int getSchemaVersion() {
      return this.pipelineConfiguration.getSchemaVersion();
   }

   public String getPipelineId() {
      return this.pipelineConfiguration.getPipelineId();
   }

   public int getVersion() {
      return this.pipelineConfiguration.getVersion();
   }

   public String getTitle() {
      return this.pipelineConfiguration.getTitle() == null ? this.pipelineConfiguration.getInfo().getPipelineId() : this.pipelineConfiguration.getTitle();
   }

   public String getDescription() {
      return this.pipelineConfiguration.getDescription();
   }

   public PipelineInfoJson getInfo() {
      return BeanHelper.wrapPipelineInfo(this.pipelineConfiguration.getInfo());
   }

   public List getFragments() {
      return BeanHelper.wrapPipelineFragmentConfigurations(this.pipelineConfiguration.getFragments());
   }

   public List getStages() {
      if (CollectionUtils.isEmpty(this.pipelineConfiguration.getFragments())) {
         return BeanHelper.wrapStageConfigurations(this.pipelineConfiguration.getStages());
      } else {
         List originalStages = (List)this.pipelineConfiguration.getOriginalStages().stream().map((stageConfiguration) -> {
            return (StageConfiguration)this.pipelineConfiguration.getStages().stream().filter((upgraded) -> {
               return upgraded.getInstanceName().equals(stageConfiguration.getInstanceName());
            }).findFirst().orElse(stageConfiguration);
         }).collect(Collectors.toList());
         return BeanHelper.wrapStageConfigurations(originalStages);
      }
   }

   public StageConfigurationJson getErrorStage() {
      return BeanHelper.wrapStageConfiguration(this.pipelineConfiguration.getErrorStage());
   }

   public StageConfigurationJson getStatsAggregatorStage() {
      return BeanHelper.wrapStageConfiguration(this.pipelineConfiguration.getStatsAggregatorStage());
   }

   public UUID getUuid() {
      return this.pipelineConfiguration.getUuid();
   }

   public IssuesJson getIssues() {
      return BeanHelper.wrapIssues(this.pipelineConfiguration.getIssues());
   }

   public boolean isValid() {
      return this.pipelineConfiguration.isValid();
   }

   public boolean isPreviewable() {
      return this.pipelineConfiguration.isPreviewable();
   }

   public List getConfiguration() {
      return BeanHelper.wrapConfigConfiguration(this.pipelineConfiguration.getConfiguration());
   }

   public Map getUiInfo() {
      return this.pipelineConfiguration.getUiInfo();
   }

   public Map getMetadata() {
      return this.pipelineConfiguration.getMetadata();
   }

   public List getStartEventStages() {
      return BeanHelper.wrapStageConfigurations(this.pipelineConfiguration.getStartEventStages());
   }

   public List getStopEventStages() {
      return BeanHelper.wrapStageConfigurations(this.pipelineConfiguration.getStopEventStages());
   }

   public StageConfigurationJson getTestOriginStage() {
      return BeanHelper.wrapStageConfiguration(this.pipelineConfiguration.getTestOriginStage());
   }

   @JsonIgnore
   public PipelineConfiguration getPipelineConfiguration() {
      return this.pipelineConfiguration;
   }
}
