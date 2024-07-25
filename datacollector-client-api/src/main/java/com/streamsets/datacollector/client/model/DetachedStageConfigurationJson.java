package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DetachedStageConfigurationJson {
   private Integer schemaVersion = null;
   private StageConfigurationJson stageConfiguration = null;
   private IssuesJson issues = null;

   public Integer getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(Integer schemaVersion) {
      this.schemaVersion = schemaVersion;
   }

   public StageConfigurationJson getStageConfiguration() {
      return this.stageConfiguration;
   }

   public void setStageConfiguration(StageConfigurationJson stageConfiguration) {
      this.stageConfiguration = stageConfiguration;
   }

   public IssuesJson getIssues() {
      return this.issues;
   }

   public void setIssues(IssuesJson issues) {
      this.issues = issues;
   }
}
