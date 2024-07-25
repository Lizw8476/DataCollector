package com.streamsets.datacollector.validation;

import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.DetachedConnectionConfiguration;
import com.streamsets.datacollector.configupgrade.ConnectionConfigurationUpgrader;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import java.util.ArrayList;
import java.util.List;

public class DetachedConnectionValidator {
   protected final Issues issues;
   private final StageLibraryTask stageLibraryTask;
   private final DetachedConnectionConfiguration connectionConf;

   public DetachedConnectionValidator(StageLibraryTask stageLibrary, DetachedConnectionConfiguration DetachedConnectionConfiguration) {
      this.stageLibraryTask = stageLibrary;
      this.connectionConf = DetachedConnectionConfiguration;
      this.issues = new Issues();
   }

   public DetachedConnectionConfiguration validate(boolean forceUpgrade) {
      ConnectionDefinition connDef = this.stageLibraryTask.getConnection(this.connectionConf.getConnectionConfiguration().getType());
      this.connectionConf.setLatestAvailableVersion(connDef.getVersion());
      List originalConfigs = new ArrayList();
      originalConfigs.addAll(this.connectionConf.getConnectionConfiguration().getConfiguration());
      int originalVersion = this.connectionConf.getConnectionConfiguration().getVersion();
      this.upgrade();
      if (this.issues.hasIssues()) {
         return this.connectionConf;
      } else {
         ValidationUtil.addMissingConfigsToConnection(this.stageLibraryTask, this.connectionConf.getConnectionConfiguration());
         this.validateConnectionConfiguration();
         if (!forceUpgrade) {
            this.connectionConf.getConnectionConfiguration().setConfig(originalConfigs);
            this.connectionConf.getConnectionConfiguration().setVersion(originalVersion);
         }

         return this.connectionConf;
      }
   }

   private void upgrade() {
      List issues = new ArrayList();
      ConnectionConfigurationUpgrader.get().upgradeIfNecessary((StageLibraryTask)this.stageLibraryTask, this.connectionConf.getConnectionConfiguration(), issues);
      this.issues.addAll(issues);
      this.connectionConf.setValidation(this);
   }

   private void validateConnectionConfiguration() {
      List issues = new ArrayList();
      ValidationUtil.validateConnectionConfiguration(this.stageLibraryTask, this.connectionConf.getConnectionConfiguration(), IssueCreator.getStage("Connection " + this.connectionConf.getConnectionConfiguration().getType()), issues);
      this.issues.addAll(issues);
   }

   public Issues getIssues() {
      return this.issues;
   }
}
