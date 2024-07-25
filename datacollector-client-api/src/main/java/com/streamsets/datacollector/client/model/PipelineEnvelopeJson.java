package com.streamsets.datacollector.client.model;

public class PipelineEnvelopeJson {
   private PipelineConfigurationJson pipelineConfig;
   private RuleDefinitionsJson pipelineRules;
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

   public DefinitionsJson getLibraryDefinitions() {
      return this.libraryDefinitions;
   }

   public void setLibraryDefinitions(DefinitionsJson libraryDefinitions) {
      this.libraryDefinitions = libraryDefinitions;
   }
}
