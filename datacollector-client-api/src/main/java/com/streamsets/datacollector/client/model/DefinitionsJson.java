package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;
import java.util.Set;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DefinitionsJson {
   private String schemaVersion;
   private List<PipelineDefinitionJson> pipeline;
   private List<PipelineFragmentDefinitionJson> pipelineFragment;
   private List<PipelineRulesDefinitionJson> pipelineRules;
   private List<StageDefinitionJson> stages;
   private List<ServiceDefinitionJson> services;
   private Map<String,Map<String, List<String>>> rulesElMetadata;
   private Map<String, Object> elCatalog;
   private Set<Object> runtimeConfigs;
   private Map<String, String> stageIcons;
   private List<String> legacyStageLibs;
   private Map<String, EventDefinitionJson> eventDefinitions;
   private String version;
   private String executorVersion;
   private String category;
   private String categoryLabel;

   public String getSchemaVersion() {
      return this.schemaVersion;
   }

   public DefinitionsJson setSchemaVersion(String schemaVersion) {
      this.schemaVersion = schemaVersion;
      return this;
   }

   public List<PipelineDefinitionJson> getPipeline() {
      return pipeline;
   }

   public void setPipeline(List<PipelineDefinitionJson> pipeline) {
      this.pipeline = pipeline;
   }

   public List<PipelineFragmentDefinitionJson> getPipelineFragment() {
      return pipelineFragment;
   }

   public void setPipelineFragment(List<PipelineFragmentDefinitionJson> pipelineFragment) {
      this.pipelineFragment = pipelineFragment;
   }

   public List<StageDefinitionJson> getStages() {
      return stages;
   }

   public List<PipelineRulesDefinitionJson> getPipelineRules() {
      return pipelineRules;
   }

   public void setPipelineRules(List<PipelineRulesDefinitionJson> pipelineRules) {
      this.pipelineRules = pipelineRules;
   }

   public void setStages(List<StageDefinitionJson> stages) {
      this.stages = stages;
   }

   public Map<String,Map<String, List<String>>> getRulesElMetadata() {
      return rulesElMetadata;
   }

   public void setRulesElMetadata(Map<String,Map<String, List<String>>> rulesElMetadata) {
      this.rulesElMetadata = rulesElMetadata;
   }

   public Map<String, Object> getElCatalog() {
      return elCatalog;
   }

   public void setElCatalog(Map<String, Object> elCatalog) {
      this.elCatalog = elCatalog;
   }

   public Set<Object> getRuntimeConfigs() {
      return runtimeConfigs;
   }

   public void setRuntimeConfigs(Set<Object> runtimeConfigs) {
      this.runtimeConfigs = runtimeConfigs;
   }

   public Map<String, String> getStageIcons() {
      return stageIcons;
   }

   public void setStageIcons(Map<String, String> stageIcons) {
      this.stageIcons = stageIcons;
   }

   public List<ServiceDefinitionJson> getServices() {
      return services;
   }

   public void setServices(List<ServiceDefinitionJson> services) {
      this.services = services;
   }

   public List<String> getLegacyStageLibs() {
      return legacyStageLibs;
   }

   public void setLegacyStageLibs(List<String> legacyStageLibs) {
      this.legacyStageLibs = legacyStageLibs;
   }

   public Map<String, EventDefinitionJson> getEventDefinitions() {
      return eventDefinitions;
   }

   public void setEventDefinitions(Map<String, EventDefinitionJson> eventDefinitions) {
      this.eventDefinitions = eventDefinitions;
   }

   public String getVersion() {
      return version;
   }

   public DefinitionsJson setVersion(String version) {
      this.version = version;
      return this;
   }

   public String getExecutorVersion() {
      return executorVersion;
   }

   public DefinitionsJson setExecutorVersion(String executorVersion) {
      this.executorVersion = executorVersion;
      return this;
   }

   public String getCategory() {
      return category;
   }

   public DefinitionsJson setCategory(String category) {
      this.category = category;
      return this;
   }

   public String getCategoryLabel() {
      return categoryLabel;
   }

   public DefinitionsJson setCategoryLabel(String categoryLabel) {
      this.categoryLabel = categoryLabel;
      return this;
   }
}
