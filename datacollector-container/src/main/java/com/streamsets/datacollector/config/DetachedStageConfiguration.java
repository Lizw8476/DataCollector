package com.streamsets.datacollector.config;

import com.streamsets.datacollector.validation.DetachedStageValidator;
import com.streamsets.datacollector.validation.Issues;

public class DetachedStageConfiguration {
   public static final int CURRENT_VERSION = 1;
   int schemaVersion;
   StageConfiguration stageConfiguration;
   Issues issues;

   public DetachedStageConfiguration() {
      this(1, null);
   }

   public DetachedStageConfiguration(StageConfiguration stageConfiguration) {
      this(1, stageConfiguration);
   }

   public DetachedStageConfiguration(int schemaVersion, StageConfiguration stageConfiguration) {
      this.schemaVersion = schemaVersion;
      this.stageConfiguration = stageConfiguration;
   }

   public int getSchemaVersion() {
      return this.schemaVersion;
   }

   public StageConfiguration getStageConfiguration() {
      return this.stageConfiguration;
   }

   public Issues getIssues() {
      return this.issues;
   }

   public void setValidation(DetachedStageValidator validation) {
      this.issues = validation.getIssues();
   }
}
