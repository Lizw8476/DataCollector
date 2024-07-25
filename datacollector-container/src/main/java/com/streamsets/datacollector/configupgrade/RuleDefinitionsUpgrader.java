package com.streamsets.datacollector.configupgrade;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.datacollector.validation.ValidationError;
import com.streamsets.pipeline.api.Config;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RuleDefinitionsUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineConfigurationUpgrader.class);
   private static final RuleDefinitionsUpgrader UPGRADER = new RuleDefinitionsUpgrader() {
   };

   public static RuleDefinitionsUpgrader get() {
      return UPGRADER;
   }

   private RuleDefinitionsUpgrader() {
   }

   public RuleDefinitions upgradeIfNecessary(String pipelineId, RuleDefinitions ruleDefinitions, List issues) {
      Preconditions.checkArgument(issues.size() == 0, "Given list of issues must be empty.");
      boolean upgrade = this.needsSchemaUpgrade(ruleDefinitions, issues);
      if (upgrade && issues.isEmpty()) {
         ruleDefinitions = this.upgradeSchema(pipelineId, ruleDefinitions, issues);
      }

      if (issues.isEmpty()) {
         this.upgrade(ruleDefinitions, issues);
      }

      return issues.isEmpty() ? ruleDefinitions : null;
   }

   private boolean needsSchemaUpgrade(RuleDefinitions ruleDefinitions, List ownIssues) {
      return ruleDefinitions.getSchemaVersion() != 3;
   }

   private RuleDefinitions upgradeSchema(String pipelineId, RuleDefinitions ruleDefinitions, List issues) {
      LOG.debug("Upgrading schema from version {} on rule definitions for pipeline {}", ruleDefinitions.getSchemaVersion(), pipelineId);
      switch (ruleDefinitions.getSchemaVersion()) {
         case 0:
         case 1:
         case 2:
            this.upgradeSchema2to3(ruleDefinitions, issues);
            break;
         default:
            issues.add(IssueCreator.getStage(null).create(ValidationError.VALIDATION_0000, ruleDefinitions.getSchemaVersion()));
      }

      ruleDefinitions.setSchemaVersion(3);
      return issues.isEmpty() ? ruleDefinitions : null;
   }

   private void upgradeSchema2to3(RuleDefinitions ruleDefinitions, List issues) {
      if (ruleDefinitions.getConfiguration() == null) {
         ruleDefinitions.setConfiguration(new ArrayList());
      }

      if (!CollectionUtils.isEmpty(ruleDefinitions.getEmailIds())) {
         List configList = ruleDefinitions.getConfiguration();

         for(int i = 0; i < configList.size(); ++i) {
            Config config = (Config)configList.get(i);
            if (config.getName().equals("emailIDs")) {
               configList.remove(config);
               break;
            }
         }

         configList.add(new Config("emailIDs", ruleDefinitions.getEmailIds()));
      }

   }

   private StageDefinition getRulesDefinition() {
      return PipelineBeanCreator.RULES_DEFINITION;
   }

   private void upgrade(RuleDefinitions ruleDefinitions, List issues) {
      StageConfiguration rulesConfAsStageConf = PipelineBeanCreator.getRulesConfAsStageConf(ruleDefinitions);
      if (PipelineConfigurationUpgrader.needsUpgrade(null, this.getRulesDefinition(), rulesConfAsStageConf, issues)) {
         rulesConfAsStageConf = PipelineConfigurationUpgrader.upgradeIfNeeded(null, (StageDefinition)this.getRulesDefinition(), (StageConfiguration)rulesConfAsStageConf, (List)issues);
         ruleDefinitions.setConfiguration(rulesConfAsStageConf.getConfiguration());
         ruleDefinitions.setVersion(rulesConfAsStageConf.getStageVersion());
      }

   }

   // $FF: synthetic method
   RuleDefinitionsUpgrader(Object x0) {
      this();
   }
}
