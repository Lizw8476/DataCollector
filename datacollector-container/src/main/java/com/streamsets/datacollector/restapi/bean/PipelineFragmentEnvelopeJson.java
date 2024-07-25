package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

public class PipelineFragmentEnvelopeJson {
   private PipelineFragmentConfigurationJson pipelineFragmentConfig;
   private RuleDefinitionsJson pipelineRules;
   @JsonIgnore
   private DefinitionsJson libraryDefinitions;

   public PipelineFragmentConfigurationJson getPipelineFragmentConfig() {
      return this.pipelineFragmentConfig;
   }

   public void setPipelineFragmentConfig(PipelineFragmentConfigurationJson pipelineFragmentConfig) {
      this.pipelineFragmentConfig = pipelineFragmentConfig;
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
