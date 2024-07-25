package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PipelineConfigurationJson {
   private Integer schemaVersion = null;
   private Integer version = null;
   private String pipelineId = null;
   private String uuid = null;
   private String title = null;
   private String description = null;
   private List<ConfigConfigurationJson> configuration = new ArrayList<>();
   private Map<String, Object> uiInfo = new HashMap<>();
   private List<StageConfigurationJson> stages = new ArrayList<>();
   private StageConfigurationJson errorStage = null;
   private StageConfigurationJson testOriginStage = null;
   private PipelineInfoJson info = null;
   private IssuesJson issues = null;
   private Boolean valid = null;
   private Boolean previewable = null;
   private StageConfigurationJson statsAggregatorStage = null;
   private Map<String, Object> metadata = new HashMap<>();
   private List<StageConfigurationJson> startEventStages;
   private List<StageConfigurationJson> stopEventStages;
   private List<PipelineFragmentConfigurationJson> fragments = new ArrayList<>();

   public Integer getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(Integer schemaVersion) {
      this.schemaVersion = schemaVersion;
   }

   public Integer getVersion() {
      return this.version;
   }

   public void setVersion(Integer version) {
      this.version = version;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   public String getUuid() {
      return this.uuid;
   }

   public void setUuid(String uuid) {
      this.uuid = uuid;
   }

   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public List<ConfigConfigurationJson> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(List<ConfigConfigurationJson> configuration) {
      this.configuration = configuration;
   }

   public Map<String, Object> getUiInfo() {
      return this.uiInfo;
   }

   public void setUiInfo(Map<String, Object> uiInfo) {
      this.uiInfo = uiInfo;
   }

   public List<StageConfigurationJson> getStages() {
      return this.stages;
   }

   public void setStages(List<StageConfigurationJson> stages) {
      this.stages = stages;
   }

   public StageConfigurationJson getErrorStage() {
      return this.errorStage;
   }

   public void setErrorStage(StageConfigurationJson errorStage) {
      this.errorStage = errorStage;
   }

   public StageConfigurationJson getTestOriginStage() {
      return this.testOriginStage;
   }

   public void setTestOriginStage(StageConfigurationJson testOriginStage) {
      this.testOriginStage = testOriginStage;
   }

   public PipelineInfoJson getInfo() {
      return this.info;
   }

   public void setInfo(PipelineInfoJson info) {
      this.info = info;
   }

   public IssuesJson getIssues() {
      return this.issues;
   }

   public void setIssues(IssuesJson issues) {
      this.issues = issues;
   }

   public Boolean getValid() {
      return this.valid;
   }

   public void setValid(Boolean valid) {
      this.valid = valid;
   }

   public Boolean getPreviewable() {
      return this.previewable;
   }

   public void setPreviewable(Boolean previewable) {
      this.previewable = previewable;
   }

   public StageConfigurationJson getStatsAggregatorStage() {
      return this.statsAggregatorStage;
   }

   public void setStatsAggregatorStage(StageConfigurationJson statsAggregatorStage) {
      this.statsAggregatorStage = statsAggregatorStage;
   }

   public Map<String, Object> getMetadata() {
      return this.metadata;
   }

   public void setMetadata(Map<String, Object> metadata) {
      this.metadata = metadata;
   }

   public List<StageConfigurationJson> getStartEventStages() {
      return this.startEventStages;
   }

   public void setStartEventStages(List<StageConfigurationJson> startEventStages) {
      this.startEventStages = startEventStages;
   }

   public List<StageConfigurationJson> getStopEventStages() {
      return this.stopEventStages;
   }

   public void setStopEventStages(List<StageConfigurationJson> stopEventStages) {
      this.stopEventStages = stopEventStages;
   }

   public List<PipelineFragmentConfigurationJson> getFragments() {
      return this.fragments;
   }

   public void setFragments(List<PipelineFragmentConfigurationJson> fragments) {
      this.fragments = fragments;
   }
}
