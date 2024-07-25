package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.DetachedStageConfiguration;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DetachedStageConfigurationJson {
   private final DetachedStageConfiguration detachedStageConfiguration;

   @JsonCreator
   public DetachedStageConfigurationJson(@JsonProperty("schemaVersion") int schemaVersion, @JsonProperty("stageConfiguration") StageConfigurationJson stageConfigurationJson) {
      this.detachedStageConfiguration = new DetachedStageConfiguration(schemaVersion, BeanHelper.unwrapStageConfiguration(stageConfigurationJson));
   }

   public DetachedStageConfigurationJson(DetachedStageConfiguration detachedStageConfiguration) {
      this.detachedStageConfiguration = detachedStageConfiguration;
   }

   public int getSchemaVersion() {
      return this.detachedStageConfiguration.getSchemaVersion();
   }

   public StageConfigurationJson getStageConfiguration() {
      return BeanHelper.wrapStageConfiguration(this.detachedStageConfiguration.getStageConfiguration());
   }

   public IssuesJson getIssues() {
      return BeanHelper.wrapIssues(this.detachedStageConfiguration.getIssues());
   }

   @JsonIgnore
   public DetachedStageConfiguration getDetachedStageConfiguration() {
      return this.detachedStageConfiguration;
   }
}
