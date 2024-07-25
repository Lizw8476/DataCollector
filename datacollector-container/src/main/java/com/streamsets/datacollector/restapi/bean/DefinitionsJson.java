package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;
import java.util.Set;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DefinitionsJson {
   private String schemaVersion = "1";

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
   private Map<String, StageDefinitionJson> stageDefinitionMap;
   private List<StageDefinitionMinimalJson> stageDefinitionMinimalList;

   public String getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(String schemaVersion) {
      this.schemaVersion = schemaVersion;
   }

   public List getPipeline() {
      return this.pipeline;
   }

   public void setPipeline(List pipeline) {
      this.pipeline = pipeline;
   }

   public List getPipelineFragment() {
      return this.pipelineFragment;
   }

   public void setPipelineFragment(List pipelineFragment) {
      this.pipelineFragment = pipelineFragment;
   }

   public List getStages() {
      return this.stages;
   }

   public List getPipelineRules() {
      return this.pipelineRules;
   }

   public void setPipelineRules(List pipelineRules) {
      this.pipelineRules = pipelineRules;
   }

   public void setStages(List stages) {
      this.stages = stages;
   }

   public Map getRulesElMetadata() {
      return this.rulesElMetadata;
   }

   public void setRulesElMetadata(Map rulesElMetadata) {
      this.rulesElMetadata = rulesElMetadata;
   }

   public Map getElCatalog() {
      return this.elCatalog;
   }

   public void setElCatalog(Map elCatalog) {
      this.elCatalog = elCatalog;
   }

   public Set getRuntimeConfigs() {
      return this.runtimeConfigs;
   }

   public void setRuntimeConfigs(Set runtimeConfigs) {
      this.runtimeConfigs = runtimeConfigs;
   }

   public Map getStageIcons() {
      return this.stageIcons;
   }

   public void setStageIcons(Map stageIcons) {
      this.stageIcons = stageIcons;
   }

   public List getServices() {
      return this.services;
   }

   public void setServices(List services) {
      this.services = services;
   }

   public List getLegacyStageLibs() {
      return this.legacyStageLibs;
   }

   public void setLegacyStageLibs(List legacyStageLibs) {
      this.legacyStageLibs = legacyStageLibs;
   }

   public Map getEventDefinitions() {
      return this.eventDefinitions;
   }

   public void setEventDefinitions(Map eventDefinitions) {
      this.eventDefinitions = eventDefinitions;
   }

   public String getVersion() {
      return this.version;
   }

   public DefinitionsJson setVersion(String version) {
      this.version = version;
      return this;
   }

   public String getExecutorVersion() {
      return this.executorVersion;
   }

   public DefinitionsJson setExecutorVersion(String executorVersion) {
      this.executorVersion = executorVersion;
      return this;
   }

   public String getCategory() {
      return this.category;
   }

   public DefinitionsJson setCategory(String category) {
      this.category = category;
      return this;
   }

   public String getCategoryLabel() {
      return this.categoryLabel;
   }

   public DefinitionsJson setCategoryLabel(String categoryLabel) {
      this.categoryLabel = categoryLabel;
      return this;
   }

   public Map getStageDefinitionMap() {
      return this.stageDefinitionMap;
   }

   public void setStageDefinitionMap(Map stageDefinitionMap) {
      this.stageDefinitionMap = stageDefinitionMap;
   }

   public List getStageDefinitionMinimalList() {
      return this.stageDefinitionMinimalList;
   }

   public void setStageDefinitionMinimalList(List stageDefinitionMinimalList) {
      this.stageDefinitionMinimalList = stageDefinitionMinimalList;
   }
}
