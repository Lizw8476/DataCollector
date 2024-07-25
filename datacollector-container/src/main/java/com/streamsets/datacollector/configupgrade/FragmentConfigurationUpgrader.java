package com.streamsets.datacollector.configupgrade;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Version;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.datacollector.validation.ValidationError;
import com.streamsets.pipeline.api.Config;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FragmentConfigurationUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineConfigurationUpgrader.class);
   private static final FragmentConfigurationUpgrader UPGRADER = new FragmentConfigurationUpgrader() {
   };

   public static FragmentConfigurationUpgrader get() {
      return UPGRADER;
   }

   protected FragmentConfigurationUpgrader() {
   }

   public PipelineFragmentConfiguration upgradeIfNecessary(StageLibraryTask stageLibrary, BuildInfo buildInfo, PipelineFragmentConfiguration fragmentConfiguration, List issues) {
      Preconditions.checkArgument(issues.size() == 0, "Given list of issues must be empty.");
      if (!StringUtils.isEmpty(fragmentConfiguration.getInfo().getSdcVersion())) {
         Version createdVersion = new Version(fragmentConfiguration.getInfo().getSdcVersion());
         if (createdVersion.isGreaterThan(buildInfo.getVersion())) {
            LOG.error("Validation failed: {} vs {}", fragmentConfiguration.getInfo().getSdcVersion(), buildInfo.getVersion());
            IssueCreator issueCreator = IssueCreator.getPipeline();
            issues.add(issueCreator.create(ValidationError.VALIDATION_0096, fragmentConfiguration.getInfo().getSdcVersion(), buildInfo.getVersion()));
            return null;
         }
      }

      boolean upgrade = this.needsSchemaUpgrade(fragmentConfiguration);
      if (upgrade && issues.isEmpty()) {
         fragmentConfiguration = this.upgradeSchema(fragmentConfiguration, issues);
      }

      upgrade = this.needsUpgrade(stageLibrary, fragmentConfiguration, issues);
      if (upgrade && issues.isEmpty()) {
         fragmentConfiguration = this.upgrade(stageLibrary, fragmentConfiguration, issues);
      }

      if (issues.isEmpty()) {
         fragmentConfiguration.getInfo().setSdcVersion(buildInfo.getVersion());
      }

      return issues.isEmpty() ? fragmentConfiguration : null;
   }

   private boolean needsSchemaUpgrade(PipelineFragmentConfiguration ruleDefinitions) {
      return ruleDefinitions.getSchemaVersion() != 2;
   }

   private PipelineFragmentConfiguration upgradeSchema(PipelineFragmentConfiguration fragmentConfiguration, List issues) {
      LOG.debug("Upgrading schema from version {} for pipeline fragment {}", fragmentConfiguration.getSchemaVersion(), fragmentConfiguration.getPipelineId());
      switch (fragmentConfiguration.getSchemaVersion()) {
         case 0:
         case 1:
            this.upgradeSchema2to3(fragmentConfiguration, issues);
            break;
         default:
            issues.add(IssueCreator.getStage(null).create(ValidationError.VALIDATION_0000, fragmentConfiguration.getSchemaVersion()));
      }

      fragmentConfiguration.setSchemaVersion(2);
      return issues.isEmpty() ? fragmentConfiguration : null;
   }

   private void upgradeSchema2to3(PipelineFragmentConfiguration fragmentConfiguration, List issues) {
      fragmentConfiguration.setTestOriginStage(null);
   }

   private StageDefinition getFragmentDefinition() {
      return PipelineBeanCreator.FRAGMENT_DEFINITION;
   }

   private PipelineFragmentConfiguration upgrade(StageLibraryTask library, PipelineFragmentConfiguration fragmentConfiguration, List issues) {
      StageConfiguration fragmentConfAsStageConf = PipelineBeanCreator.getPipelineConfAsStageConf(fragmentConfiguration);
      if (PipelineConfigurationUpgrader.needsUpgrade(library, this.getFragmentDefinition(), fragmentConfAsStageConf, issues)) {
         PipelineConfigurationUpgrader.upgradeIfNeeded(library, this.getFragmentDefinition(), fragmentConfAsStageConf, issues);
      }

      List ownIssues = new ArrayList();
      List stageInstances = new ArrayList();
      StageConfiguration testOrigin = fragmentConfiguration.getTestOriginStage();
      if (testOrigin != null) {
         testOrigin = PipelineConfigurationUpgrader.upgradeIfNeeded(library, testOrigin, ownIssues);
      }

      Iterator var8 = fragmentConfiguration.getStages().iterator();

      while(var8.hasNext()) {
         StageConfiguration stageConf = (StageConfiguration)var8.next();
         stageConf = PipelineConfigurationUpgrader.upgradeIfNeeded(library, stageConf, ownIssues);
         stageInstances.add(stageConf);
      }

      if (ownIssues.isEmpty()) {
         fragmentConfiguration.setTestOriginStage(testOrigin);
         fragmentConfiguration.setStages(stageInstances);
         if (testOrigin != null) {
            fragmentConfAsStageConf.addConfig(new Config("testOriginStage", PipelineConfigurationUpgrader.stageToUISelect(testOrigin)));
         }

         fragmentConfiguration.setConfiguration(fragmentConfAsStageConf.getConfiguration());
         fragmentConfiguration.setVersion(fragmentConfAsStageConf.getStageVersion());
      } else {
         issues.addAll(ownIssues);
         fragmentConfiguration = null;
      }

      return fragmentConfiguration;
   }

   boolean needsUpgrade(StageLibraryTask library, PipelineFragmentConfiguration fragmentConfiguration, List issues) {
      StageConfiguration pipelineConfs = PipelineBeanCreator.getPipelineConfAsStageConf(fragmentConfiguration);
      boolean upgrade = PipelineConfigurationUpgrader.needsUpgrade(library, this.getFragmentDefinition(), pipelineConfs, issues);
      if (fragmentConfiguration.getTestOriginStage() != null) {
         upgrade |= PipelineConfigurationUpgrader.needsUpgrade(library, fragmentConfiguration.getTestOriginStage(), issues);
      }

      StageConfiguration conf;
      for(Iterator var6 = fragmentConfiguration.getStages().iterator(); var6.hasNext(); upgrade |= PipelineConfigurationUpgrader.needsUpgrade(library, conf, issues)) {
         conf = (StageConfiguration)var6.next();
      }

      return upgrade;
   }
}
