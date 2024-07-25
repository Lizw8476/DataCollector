package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

public class PipelineEnvelopeJson {
   private PipelineConfigurationJson pipelineConfig;
   private RuleDefinitionsJson pipelineRules;
   @JsonIgnore
   private DefinitionsJson libraryDefinitions;

   public PipelineConfigurationJson getPipelineConfig() {
      return this.pipelineConfig;
   }

   public void setPipelineConfig(PipelineConfigurationJson pipelineConfig) {
      this.pipelineConfig = pipelineConfig;
   }

   public RuleDefinitionsJson getPipelineRules() {
      return this.pipelineRules;
   }

   public void setPipelineRules(RuleDefinitionsJson pipelineRules) {
      this.pipelineRules = pipelineRules;
   }

   @JsonProperty("libraryDefinitions")
   public DefinitionsJson getLibraryDefinitions() {
      return this.libraryDefinitions;
   }

   @JsonIgnore
   public void setLibraryDefinitions(DefinitionsJson libraryDefinitions) {
      this.libraryDefinitions = libraryDefinitions;
   }
}
