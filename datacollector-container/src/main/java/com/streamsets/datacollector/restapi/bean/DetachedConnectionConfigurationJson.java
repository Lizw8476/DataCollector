package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.DetachedConnectionConfiguration;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DetachedConnectionConfigurationJson {
   private final DetachedConnectionConfiguration detachedConnectionConfigurationJson;

   @JsonCreator
   public DetachedConnectionConfigurationJson(@JsonProperty("schemaVersion") int schemaVersion, @JsonProperty("connectionConfiguration") ConnectionConfigurationJson connectionConfigurationJson) {
      this.detachedConnectionConfigurationJson = new DetachedConnectionConfiguration(schemaVersion, BeanHelper.unwrapConnectionConfiguration(connectionConfigurationJson));
   }

   public DetachedConnectionConfigurationJson(DetachedConnectionConfiguration detachedConnectionConfigurationJson) {
      this.detachedConnectionConfigurationJson = detachedConnectionConfigurationJson;
   }

   public int getSchemaVersion() {
      return this.detachedConnectionConfigurationJson.getSchemaVersion();
   }

   public ConnectionConfigurationJson getConnectionConfiguration() {
      return BeanHelper.wrapConnectionConfiguration(this.detachedConnectionConfigurationJson.getConnectionConfiguration());
   }

   public IssuesJson getIssues() {
      return BeanHelper.wrapIssues(this.detachedConnectionConfigurationJson.getIssues());
   }

   public int getLatestAvailableVersion() {
      return this.detachedConnectionConfigurationJson.getLatestAvailableVersion();
   }

   @JsonIgnore
   public DetachedConnectionConfiguration getDetachedConnectionConfiguration() {
      return this.detachedConnectionConfigurationJson;
   }
}
