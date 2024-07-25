package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DetachedConnectionConfigurationJson {
   private Integer schemaVersion = null;
   private ConnectionConfigurationJson connectionConfiguration = null;
   private IssuesJson issues = null;

   public Integer getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(Integer schemaVersion) {
      this.schemaVersion = schemaVersion;
   }

   public ConnectionConfigurationJson getConnectionConfiguration() {
      return this.connectionConfiguration;
   }

   public void setConnectionConfiguration(ConnectionConfigurationJson connectionConfiguration) {
      this.connectionConfiguration = connectionConfiguration;
   }

   public IssuesJson getIssues() {
      return this.issues;
   }

   public void setIssues(IssuesJson issues) {
      this.issues = issues;
   }
}
