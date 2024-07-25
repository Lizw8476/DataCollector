package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PipelineFragmentConfigurationJson implements Serializable {
   private final PipelineFragmentConfiguration fragmentConfiguration;
   @JsonProperty("fragments")
   private List<PipelineFragmentConfigurationJson> fragments;

   public PipelineFragmentConfigurationJson(
           @JsonProperty("schemaVersion") int schemaVersion,
           @JsonProperty("version") int version,
           @JsonProperty("fragmentId") String fragmentId,
           @JsonProperty("fragmentInstanceId") String fragmentInstanceId,
           @JsonProperty("title") String title,
           @JsonProperty("description") String description,
           @JsonProperty("uuid") UUID uuid,
           @JsonProperty("configuration") List<ConfigConfigurationJson> configuration,
           @JsonProperty("uiInfo") Map<String, Object> uiInfo,
           @JsonProperty("stages") List<StageConfigurationJson> stages,
           @JsonProperty("info") PipelineInfoJson pipelineInfo,
           @JsonProperty("metadata") Map<String, Object> metadata,
           @JsonProperty("testOriginStage") StageConfigurationJson testOriginStage) {
      this.fragmentConfiguration = new PipelineFragmentConfiguration(uuid, version, schemaVersion, title, fragmentId, fragmentInstanceId, description, BeanHelper.unwrapPipelineFragementConfigurations(this.fragments), BeanHelper.unwrapStageConfigurations(stages), uiInfo, BeanHelper.unwrapConfigConfiguration(configuration), BeanHelper.unwrapStageConfiguration(testOriginStage));
      this.fragmentConfiguration.setPipelineInfo(BeanHelper.unwrapPipelineInfo(pipelineInfo));
      this.fragmentConfiguration.setMetadata(metadata);
   }

   public PipelineFragmentConfigurationJson(PipelineFragmentConfiguration pipelineFragmentConfiguration) {
      this.fragmentConfiguration = pipelineFragmentConfiguration;
   }

   public int getSchemaVersion() {
      return this.fragmentConfiguration.getSchemaVersion();
   }

   public String getFragmentId() {
      return this.fragmentConfiguration.getPipelineId();
   }

   public String getFragmentInstanceId() {
      return this.fragmentConfiguration.getFragmentInstanceId();
   }

   public int getVersion() {
      return this.fragmentConfiguration.getVersion();
   }

   public String getTitle() {
      return this.fragmentConfiguration.getTitle() == null ? this.fragmentConfiguration.getInfo().getPipelineId() : this.fragmentConfiguration.getTitle();
   }

   public String getDescription() {
      return this.fragmentConfiguration.getDescription();
   }

   public PipelineInfoJson getInfo() {
      return BeanHelper.wrapPipelineInfo(this.fragmentConfiguration.getInfo());
   }

   public List<PipelineFragmentConfigurationJson> getFragments() {
      return BeanHelper.wrapPipelineFragmentConfigurations(this.fragmentConfiguration.getFragments());
   }

   public void setFragments(List<PipelineFragmentConfigurationJson> fragments) {
      this.fragments = fragments;
   }

   public List<StageConfigurationJson> getStages() {
      if (CollectionUtils.isEmpty(this.fragments)) {
         return BeanHelper.wrapStageConfigurations(this.fragmentConfiguration.getStages());
      } else {
         List originalStages = (List)this.fragmentConfiguration.getOriginalStages().stream().map((stageConfiguration) -> {
            return (StageConfiguration)this.fragmentConfiguration.getStages().stream().filter((upgraded) -> {
               return upgraded.getInstanceName().equals(stageConfiguration.getInstanceName());
            }).findFirst().orElse(stageConfiguration);
         }).collect(Collectors.toList());
         return BeanHelper.wrapStageConfigurations(originalStages);
      }
   }

   public UUID getUuid() {
      return this.fragmentConfiguration.getUuid();
   }

   public IssuesJson getIssues() {
      return BeanHelper.wrapIssues(this.fragmentConfiguration.getIssues());
   }

   public boolean isValid() {
      return this.fragmentConfiguration.isValid();
   }

   public boolean isPreviewable() {
      return this.fragmentConfiguration.isPreviewable();
   }

   public List<ConfigConfigurationJson> getConfiguration() {
      return BeanHelper.wrapConfigConfiguration(this.fragmentConfiguration.getConfiguration());
   }

   public Map<String, Object> getUiInfo() {
      return this.fragmentConfiguration.getUiInfo();
   }

   public Map<String, Object> getMetadata() {
      return this.fragmentConfiguration.getMetadata();
   }

   public StageConfigurationJson getTestOriginStage() {
      return BeanHelper.wrapStageConfiguration(this.fragmentConfiguration.getTestOriginStage());
   }

   @JsonIgnore
   public PipelineFragmentConfiguration getFragmentConfiguration() {
      return this.fragmentConfiguration;
   }
}
