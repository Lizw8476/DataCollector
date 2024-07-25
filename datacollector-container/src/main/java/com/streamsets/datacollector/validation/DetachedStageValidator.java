package com.streamsets.datacollector.validation;

import com.streamsets.datacollector.config.DetachedStageConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.configupgrade.PipelineConfigurationUpgrader;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DetachedStageValidator {
   protected final Issues issues;
   private StageLibraryTask stageLibraryTask;
   private DetachedStageConfiguration stageConf;

   public DetachedStageValidator(StageLibraryTask stageLibrary, DetachedStageConfiguration detachedStageConfiguration) {
      this.stageLibraryTask = stageLibrary;
      this.stageConf = detachedStageConfiguration;
      this.issues = new Issues();
   }

   public DetachedStageConfiguration validate() {
      ValidationUtil.resolveLibraryAliases(this.stageLibraryTask, Collections.singletonList(this.stageConf.getStageConfiguration()));
      this.upgrade();
      if (this.issues.hasIssues()) {
         return this.stageConf;
      } else {
         ValidationUtil.addMissingConfigsToStage(this.stageLibraryTask, this.stageConf.getStageConfiguration());
         this.validateStageConfiguration();
         return this.stageConf;
      }
   }

   private void upgrade() {
      List issues = new ArrayList();
      StageConfiguration upgradeConf = PipelineConfigurationUpgrader.get().upgradeIfNecessary(this.stageLibraryTask, this.stageConf.getStageConfiguration(), issues);
      this.issues.addAll(issues);
      if (upgradeConf != null) {
         this.stageConf = new DetachedStageConfiguration(upgradeConf);
      }

      this.stageConf.setValidation(this);
   }

   private void validateStageConfiguration() {
      List errors = new ArrayList();
      ValidationUtil.validateStageConfiguration(this.stageLibraryTask, false, this.stageConf.getStageConfiguration(), true, IssueCreator.getStage(this.stageConf.getStageConfiguration().getInstanceName()), false, Collections.emptyMap(), errors);
      this.issues.addAll(errors);
   }

   public Issues getIssues() {
      return this.issues;
   }
}
