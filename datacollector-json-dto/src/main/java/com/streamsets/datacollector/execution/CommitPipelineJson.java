package com.streamsets.datacollector.execution;

public class CommitPipelineJson {
   private String name;
   private String commitMessage;
   private String pipelineDefinition;
   private String libraryDefinitions;
   private String rulesDefinition;

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getCommitMessage() {
      return this.commitMessage;
   }

   public void setCommitMessage(String commitMessage) {
      this.commitMessage = commitMessage;
   }

   public String getPipelineDefinition() {
      return this.pipelineDefinition;
   }

   public void setPipelineDefinition(String pipelineDefinition) {
      this.pipelineDefinition = pipelineDefinition;
   }

   public String getLibraryDefinitions() {
      return this.libraryDefinitions;
   }

   public void setLibraryDefinitions(String libraryDefinitions) {
      this.libraryDefinitions = libraryDefinitions;
   }

   public String getRulesDefinition() {
      return this.rulesDefinition;
   }

   public void setRulesDefinition(String rulesDefinition) {
      this.rulesDefinition = rulesDefinition;
   }
}
