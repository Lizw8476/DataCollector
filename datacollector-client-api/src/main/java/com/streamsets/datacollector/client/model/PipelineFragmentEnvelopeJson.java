package com.streamsets.datacollector.client.model;

public class PipelineFragmentEnvelopeJson {
   private PipelineFragmentConfigurationJson pipelineFragmentConfig;
   private RuleDefinitionsJson pipelineRules;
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

   public DefinitionsJson getLibraryDefinitions() {
      return this.libraryDefinitions;
   }

   public void setLibraryDefinitions(DefinitionsJson libraryDefinitions) {
      this.libraryDefinitions = libraryDefinitions;
   }
}
