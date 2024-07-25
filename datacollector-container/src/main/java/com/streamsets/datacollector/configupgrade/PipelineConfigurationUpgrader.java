package com.streamsets.datacollector.configupgrade;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigUpgrader;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.datacollector.util.Version;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import com.streamsets.datacollector.validation.ValidationError;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineConfigurationUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineConfigurationUpgrader.class);
   private static final PipelineConfigurationUpgrader UPGRADER = new PipelineConfigurationUpgrader() {
   };

   public static PipelineConfigurationUpgrader get() {
      return UPGRADER;
   }

   protected PipelineConfigurationUpgrader() {
   }

   public PipelineConfiguration upgradeIfNecessary(StageLibraryTask library, BuildInfo buildInfo, PipelineConfiguration pipelineConf, List issues) {
      Preconditions.checkArgument(issues.isEmpty(), "Given list of issues must be empty.");
      if (!StringUtils.isEmpty(pipelineConf.getInfo().getSdcVersion())) {
         Version createdVersion = new Version(pipelineConf.getInfo().getSdcVersion());
         if (createdVersion.isGreaterThan(buildInfo.getVersion())) {
            LOG.error("Validation failed: {} vs {}", pipelineConf.getInfo().getSdcVersion(), buildInfo.getVersion());
            IssueCreator issueCreator = IssueCreator.getPipeline();
            issues.add(issueCreator.create(ValidationError.VALIDATION_0096, pipelineConf.getInfo().getSdcVersion(), buildInfo.getVersion()));
            return null;
         }
      }

      Map<String, Config> pipelineConfigsSnapshot = pipelineConf.getConfigurationAsMap();
      boolean upgrade = this.needsSchemaUpgrade(pipelineConf, issues);
      if (upgrade && issues.isEmpty()) {
         pipelineConf = this.upgradeSchema(library, pipelineConf, issues);
      }

      if (!issues.isEmpty()) {
         return null;
      } else {
         upgrade = this.needsUpgrade(library, pipelineConf, issues);
         if (upgrade && issues.isEmpty()) {
            pipelineConf = this.upgrade(library, pipelineConf, issues, pipelineConfigsSnapshot);
         }

         if (issues.isEmpty()) {
            pipelineConf.getInfo().setSdcVersion(buildInfo.getVersion());
         }

         return issues.isEmpty() ? pipelineConf : null;
      }
   }

   public StageConfiguration upgradeIfNecessary(StageLibraryTask libraryTask, StageConfiguration stageConf, List issues) {
      Preconditions.checkArgument(issues.isEmpty(), "Given list of issues must be empty.");
      boolean upgrade = needsUpgrade(libraryTask, stageConf, issues);
      if (upgrade) {
         stageConf = upgradeIfNeeded(libraryTask, stageConf, issues);
      }

      return issues.isEmpty() ? stageConf : null;
   }

   private boolean needsSchemaUpgrade(PipelineConfiguration pipelineConf, List ownIssues) {
      return pipelineConf.getSchemaVersion() != 6;
   }

   private PipelineConfiguration upgradeSchema(StageLibraryTask library, PipelineConfiguration pipelineConf, List issues) {
      LOG.debug("Upgrading schema from version {} on pipeline {}", pipelineConf.getSchemaVersion(), pipelineConf.getUuid());
      switch (pipelineConf.getSchemaVersion()) {
         case 1:
            this.upgradeSchema1to2(pipelineConf, issues);
         case 2:
            this.upgradeSchema2to3(pipelineConf, issues);
         case 3:
            this.upgradeSchema3to4(pipelineConf, issues);
         case 4:
            this.upgradeSchema4to5(pipelineConf, issues);
         case 5:
            this.upgradeSchema5to6(library, pipelineConf, issues);
            break;
         default:
            issues.add(IssueCreator.getPipeline().create(ValidationError.VALIDATION_0000, pipelineConf.getSchemaVersion()));
      }

      pipelineConf.setSchemaVersion(6);
      return issues.isEmpty() ? pipelineConf : null;
   }

   private void upgradeSchema1to2(PipelineConfiguration pipelineConf, List issues) {
      Iterator var3 = pipelineConf.getStages().iterator();

      while(var3.hasNext()) {
         StageConfiguration stage = (StageConfiguration)var3.next();
         this.convertEventLaneNullToEmptyList(stage);
      }

      this.convertEventLaneNullToEmptyList(pipelineConf.getErrorStage());
      this.convertEventLaneNullToEmptyList(pipelineConf.getStatsAggregatorStage());
   }

   private void upgradeSchema2to3(PipelineConfiguration pipelineConf, List issues) {
      if (pipelineConf.getPipelineId() == null) {
         pipelineConf.setPipelineId(pipelineConf.getInfo().getPipelineId());
      }

   }

   private void upgradeSchema3to4(PipelineConfiguration pipelineConf, List issues) {
      if (pipelineConf.getStartEventStages() == null) {
         pipelineConf.setStartEventStages(Collections.emptyList());
      }

      if (pipelineConf.getStopEventStages() == null) {
         pipelineConf.setStopEventStages(Collections.emptyList());
      }

   }

   private void upgradeSchema4to5(PipelineConfiguration pipelineConf, List issues) {
      Iterator var3 = pipelineConf.getStages().iterator();

      StageConfiguration stage;
      while(var3.hasNext()) {
         stage = (StageConfiguration)var3.next();
         this.convertNullServiceToEmptyList(stage);
      }

      var3 = pipelineConf.getStartEventStages().iterator();

      while(var3.hasNext()) {
         stage = (StageConfiguration)var3.next();
         this.convertNullServiceToEmptyList(stage);
      }

      var3 = pipelineConf.getStopEventStages().iterator();

      while(var3.hasNext()) {
         stage = (StageConfiguration)var3.next();
         this.convertNullServiceToEmptyList(stage);
      }

      this.convertNullServiceToEmptyList(pipelineConf.getErrorStage());
      this.convertNullServiceToEmptyList(pipelineConf.getStatsAggregatorStage());
      boolean isPipelineClusterMode = PipelineConfigUpgrader.isPipelineClusterMode(pipelineConf.getConfiguration());
      if (isPipelineClusterMode && pipelineConf.getStatsAggregatorStage() != null) {
         String statsAggregatorStageNameFromStageConfig = PipelineConfigurationValidator.getStageDefQualifiedName(pipelineConf.getStatsAggregatorStage().getLibrary(), pipelineConf.getStatsAggregatorStage().getStageName(), String.valueOf(pipelineConf.getStatsAggregatorStage().getStageVersion()));
         if (statsAggregatorStageNameFromStageConfig.equals("streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1")) {
            String[] stageQualfiedParts = PipelineConfigurationValidator.getSpecialStageDefQualifiedNameParts("streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget::1");
            Utils.checkArgument(stageQualfiedParts.length == 3, Utils.format("Wrong Stage Qualified Name {}, does not contain 3 parts", new Object[]{"streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget::1"}));
            String library = stageQualfiedParts[0];
            String stageName = stageQualfiedParts[1];
            int stageVersion = Integer.parseInt(stageQualfiedParts[2]);
            pipelineConf.setStatsAggregatorStage(new StageConfiguration("Discard_StatsAggregatorStage", library, stageName, stageVersion, Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList()));
         }
      }

   }

   private void upgradeSchema5to6(StageLibraryTask library, PipelineConfiguration pipelineConf, List issues) {
      if (pipelineConf.getErrorStage() == null) {
         StageConfiguration testOriginStageInstance = PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(library, "streamsets-datacollector-dev-lib", "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource", "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource_TestOriginStage", "Test Origin - ");
         if (testOriginStageInstance != null) {
            testOriginStageInstance.setOutputLanes(ImmutableList.of(testOriginStageInstance.getInstanceName() + "OutputLane1"));
            pipelineConf.setTestOriginStage(testOriginStageInstance);
         }
      }

   }

   private void convertNullServiceToEmptyList(StageConfiguration stage) {
      if (stage != null && stage.getServices() == null) {
         stage.setServices(Collections.emptyList());
      }

   }

   private void convertEventLaneNullToEmptyList(StageConfiguration stage) {
      if (stage != null && stage.getEventLanes() == null) {
         stage.setEventLanes(Collections.emptyList());
      }

   }

   public StageDefinition getPipelineDefinition() {
      return PipelineBeanCreator.PIPELINE_DEFINITION;
   }

   boolean needsUpgrade(StageLibraryTask library, PipelineConfiguration pipelineConf, List issues) {
      StageConfiguration pipelineConfs = PipelineBeanCreator.getPipelineConfAsStageConf(pipelineConf);
      boolean upgrade = needsUpgrade(library, this.getPipelineDefinition(), pipelineConfs, issues);
      StageConfiguration statsAggTargetConf = pipelineConf.getStatsAggregatorStage();
      if (statsAggTargetConf != null) {
         upgrade |= needsUpgrade(library, statsAggTargetConf, issues);
      }

      StageConfiguration errorStageConf = pipelineConf.getErrorStage();
      if (errorStageConf != null) {
         upgrade |= needsUpgrade(library, errorStageConf, issues);
      }

      Iterator var8;
      StageConfiguration conf;
      if (pipelineConf.getStartEventStages() != null) {
         for(var8 = pipelineConf.getStartEventStages().iterator(); var8.hasNext(); upgrade |= needsUpgrade(library, conf, issues)) {
            conf = (StageConfiguration)var8.next();
         }
      }

      if (pipelineConf.getStopEventStages() != null) {
         for(var8 = pipelineConf.getStopEventStages().iterator(); var8.hasNext(); upgrade |= needsUpgrade(library, conf, issues)) {
            conf = (StageConfiguration)var8.next();
         }
      }

      if (pipelineConf.getTestOriginStage() != null) {
         upgrade |= needsUpgrade(library, pipelineConf.getTestOriginStage(), issues);
      }

      for(var8 = pipelineConf.getStages().iterator(); var8.hasNext(); upgrade |= needsUpgrade(library, conf, issues)) {
         conf = (StageConfiguration)var8.next();
      }

      return upgrade;
   }

   static boolean needsUpgrade(StageLibraryTask library, StageConfiguration conf, List issues) {
      StageDefinition def = library.getStage(conf.getLibrary(), conf.getStageName(), false);
      return needsUpgrade(library, def, conf, issues);
   }

   static boolean needsUpgrade(StageLibraryTask library, StageDefinition def, StageConfiguration conf, List issues) {
      boolean upgrade = false;
      if (def == null) {
         if (library.getLegacyStageLibs().contains(conf.getLibrary())) {
            issues.add(IssueCreator.getStage(conf.getInstanceName()).create(ContainerError.CONTAINER_0905, conf.getLibrary()));
         } else {
            issues.add(IssueCreator.getStage(conf.getInstanceName()).create(ContainerError.CONTAINER_0901, conf.getLibrary(), conf.getStageName()));
         }
      } else {
         Iterator var5 = conf.getServices().iterator();

         while(var5.hasNext()) {
            ServiceConfiguration serviceConf = (ServiceConfiguration)var5.next();
            ServiceDefinition serviceDef = library.getServiceDefinition(serviceConf.getService(), false);
            if (serviceDef == null) {
               issues.add(IssueCreator.getStage(conf.getInstanceName()).create(ContainerError.CONTAINER_0903, conf.getLibrary(), conf.getStageName()));
            } else {
               upgrade |= needsUpgrade(serviceDef.getVersion(), serviceConf.getServiceVersion(), IssueCreator.getService(conf.getInstanceName(), serviceConf.getService().getName()), issues);
            }
         }

         upgrade |= needsUpgrade(def.getVersion(), conf.getStageVersion(), IssueCreator.getStage(conf.getInstanceName()), issues);
      }

      return upgrade;
   }

   static boolean needsUpgrade(int defVersion, int currentVersion, IssueCreator issueCreator, List issues) {
      boolean upgrade = false;
      int versionDiff = defVersion - currentVersion;
      versionDiff = Integer.compare(versionDiff, 0);
      switch (versionDiff) {
         case -1:
            issues.add(issueCreator.create(ContainerError.CONTAINER_0902, currentVersion, defVersion));
         case 0:
            break;
         case 1:
            upgrade = true;
            break;
         default:
            throw new IllegalStateException("Unexpected version diff " + versionDiff);
      }

      return upgrade;
   }

   PipelineConfiguration upgrade(StageLibraryTask library, PipelineConfiguration pipelineConf, List issues) {
      return this.upgrade(library, pipelineConf, issues, new HashMap());
   }

   PipelineConfiguration upgrade(StageLibraryTask library, PipelineConfiguration pipelineConf, List issues, Map extraConfigs) {
      List ownIssues = new ArrayList();
      StageConfiguration pipelineConfs = PipelineBeanCreator.getPipelineConfAsStageConf(pipelineConf);
      StageConfiguration errorStageConf;
      if (needsUpgrade(library, this.getPipelineDefinition(), pipelineConfs, issues)) {
         String sourceName = null;
         Iterator var8 = pipelineConf.getStages().iterator();

         while(var8.hasNext()) {
            errorStageConf = (StageConfiguration)var8.next();
            if (errorStageConf.getInputLanes().isEmpty()) {
               sourceName = errorStageConf.getStageName();
            }
         }

         List configList = pipelineConfs.getConfiguration();
         configList.add(new Config("sourceName", sourceName));
         pipelineConfs.setConfig(configList);
         pipelineConfs = upgradeIfNeeded(library, this.getPipelineDefinition(), pipelineConfs, issues);
         configList = pipelineConfs.getConfiguration();
         int index = -1;

         for(int i = 0; i < configList.size(); ++i) {
            Config config = (Config)configList.get(i);
            if (config.getName().equals("sourceName")) {
               index = i;
               break;
            }
         }

         configList.remove(index);
         pipelineConfs.setConfig(configList);
      }

      List stageConfs = new ArrayList();
      StageConfiguration statsAggregatorStageConf = pipelineConf.getStatsAggregatorStage();
      if (statsAggregatorStageConf != null) {
         statsAggregatorStageConf = upgradeIfNeeded(library, statsAggregatorStageConf, ownIssues);
      }

      errorStageConf = pipelineConf.getErrorStage();
      if (errorStageConf != null) {
         errorStageConf = upgradeIfNeeded(library, errorStageConf, ownIssues);
      }

      List startEventStages = new ArrayList();
      StageConfiguration testOrigin;
      StageConfiguration conf;
      if (pipelineConf.getStartEventStages() != null) {
         Iterator var20 = pipelineConf.getStartEventStages().iterator();

         while(var20.hasNext()) {
            testOrigin = (StageConfiguration)var20.next();
            conf = upgradeIfNeeded(library, testOrigin, ownIssues);
            startEventStages.add(conf);
         }
      }

      List stopEventStages = new ArrayList();
      StageConfiguration stageConf;
      if (pipelineConf.getStopEventStages() != null) {
         Iterator var22 = pipelineConf.getStopEventStages().iterator();

         while(var22.hasNext()) {
            conf = (StageConfiguration)var22.next();
            stageConf = upgradeIfNeeded(library, conf, ownIssues);
            stopEventStages.add(stageConf);
         }
      }

      testOrigin = pipelineConf.getTestOriginStage();
      if (testOrigin != null) {
         testOrigin = upgradeIfNeeded(library, testOrigin, ownIssues);
      }

      Iterator var23 = pipelineConf.getStages().iterator();

      while(var23.hasNext()) {
         stageConf = (StageConfiguration)var23.next();
         stageConf = upgradeIfNeeded(library, stageConf, issues, extraConfigs);
         if (stageConf != null) {
            stageConfs.add(stageConf);
         }
      }

      if (ownIssues.isEmpty()) {
         pipelineConf.setErrorStage(errorStageConf);
         pipelineConf.setStatsAggregatorStage(statsAggregatorStageConf);
         pipelineConf.setStartEventStages(startEventStages);
         pipelineConf.setStopEventStages(stopEventStages);
         pipelineConf.setTestOriginStage(testOrigin);
         pipelineConf.setStages(stageConfs);
         if (errorStageConf != null) {
            pipelineConfs.addConfig(new Config("badRecordsHandling", stageToUISelect(errorStageConf)));
         }

         if (statsAggregatorStageConf != null) {
            pipelineConfs.addConfig(new Config("statsAggregatorStage", stageToUISelect(statsAggregatorStageConf)));
         }

         if (startEventStages.size() == 1) {
            pipelineConfs.addConfig(new Config("startEventStage", stageToUISelect((StageConfiguration)startEventStages.get(0))));
         }

         if (stopEventStages.size() == 1) {
            pipelineConfs.addConfig(new Config("stopEventStage", stageToUISelect((StageConfiguration)stopEventStages.get(0))));
         }

         if (testOrigin != null) {
            pipelineConfs.addConfig(new Config("testOriginStage", stageToUISelect(testOrigin)));
         }

         pipelineConf.setConfiguration(pipelineConfs.getConfiguration());
         pipelineConf.setVersion(pipelineConfs.getStageVersion());
      } else {
         issues.addAll(ownIssues);
         pipelineConf = null;
      }

      return pipelineConf;
   }

   static String stageToUISelect(StageConfiguration stageConf) {
      return stageConf.getLibrary() + "::" + stageConf.getStageName() + "::" + stageConf.getStageVersion();
   }

   static StageConfiguration upgradeIfNeeded(StageLibraryTask library, StageConfiguration conf, List issues) {
      return upgradeIfNeeded(library, library.getStage(conf.getLibrary(), conf.getStageName(), false), conf, issues);
   }

   static StageConfiguration upgradeIfNeeded(StageLibraryTask library, StageConfiguration conf, List issues, Map extraConfigs) {
      return upgradeIfNeeded(library, library.getStage(conf.getLibrary(), conf.getStageName(), false), conf, issues, extraConfigs);
   }

   static StageConfiguration upgradeIfNeeded(StageLibraryTask library, StageDefinition def, StageConfiguration conf, List issues) {
      return upgradeIfNeeded(library, def, conf, issues, new HashMap());
   }

   static StageConfiguration upgradeIfNeeded(StageLibraryTask library, StageDefinition def, StageConfiguration conf, List issues, Map extraConfigs) {
      IssueCreator issueCreator = IssueCreator.getStage(conf.getInstanceName());
      int fromVersion = conf.getStageVersion();
      int toVersion = def.getVersion();

      try {
         upgradeStageIfNeeded(def, conf, issueCreator, issues, extraConfigs);
         conf.getServices().forEach((serviceConf) -> {
            upgradeServicesIfNeeded(library, conf, serviceConf, issueCreator.forService(serviceConf.getService().getName()), issues, extraConfigs);
         });
      } catch (Exception var9) {
         LOG.error("Unknown exception during upgrade: " + var9, var9);
         issues.add(issueCreator.create(ContainerError.CONTAINER_0900, fromVersion, toVersion, var9.toString()));
      }

      return conf;
   }

   private static ServiceConfiguration upgradeServicesIfNeeded(StageLibraryTask library, StageConfiguration stageConf, ServiceConfiguration conf, IssueCreator issueCreator, List issues, Map extraConfigs) {
      ServiceDefinition def = library.getServiceDefinition(conf.getService(), false);
      if (def == null) {
         issues.add(issueCreator.create(ContainerError.CONTAINER_0903, conf.getService().getName()));
      }

      int fromVersion = conf.getServiceVersion();
      int toVersion = def.getVersion();
      if (!needsUpgrade(toVersion, fromVersion, issueCreator, issues)) {
         return conf;
      } else {
         ClassLoader cl = Thread.currentThread().getContextClassLoader();

         try {
            LOG.warn("Upgrading service instance from version '{}' to version '{}'", conf.getServiceVersion(), def.getVersion());
            UpgradeContext upgradeContext = new UpgradeContext("", def.getName(), stageConf.getInstanceName(), fromVersion, toVersion, extraConfigs);
            List configs = def.getUpgrader().upgrade(conf.getConfiguration(), upgradeContext);
            if (!upgradeContext.registeredServices.isEmpty()) {
               throw new StageException(ContainerError.CONTAINER_0904, new Object[0]);
            }

            conf.setServiceVersion(toVersion);
            conf.setConfig(configs);
         } catch (StageException var15) {
            issues.add(issueCreator.create(var15.getErrorCode(), var15.getParams()));
         } finally {
            Thread.currentThread().setContextClassLoader(cl);
         }

         return conf;
      }
   }

   private static void upgradeStageIfNeeded(StageDefinition def, StageConfiguration conf, IssueCreator issueCreator, List issues, Map extraConfigs) {
      int fromVersion = conf.getStageVersion();
      int toVersion = def.getVersion();
      if (needsUpgrade(toVersion, fromVersion, IssueCreator.getStage(conf.getInstanceName()), issues)) {
         ClassLoader cl = Thread.currentThread().getContextClassLoader();

         try {
            Thread.currentThread().setContextClassLoader(def.getStageClassLoader());
            LOG.info("Upgrading stage '{}' instance '{}' from version '{}' to version '{}'", new Object[]{conf.getStageName(), conf.getInstanceName(), fromVersion, toVersion});
            UpgradeContext upgradeContext = new UpgradeContext(def.getLibrary(), def.getName(), conf.getInstanceName(), fromVersion, toVersion, extraConfigs);
            List configs = def.getUpgrader().upgrade(conf.getConfiguration(), upgradeContext);
            conf.setStageVersion(def.getVersion());
            conf.setConfig(configs);
            if (!upgradeContext.registeredServices.isEmpty()) {
               List services = new ArrayList();
               services.addAll(conf.getServices());
               upgradeContext.registeredServices.forEach((s, c) -> {
                  services.add(new ServiceConfiguration(s, -1, c));
               });
               conf.setServices(services);
            }
         } catch (StageException var14) {
            issues.add(issueCreator.create(var14.getErrorCode(), var14.getParams()));
         } finally {
            Thread.currentThread().setContextClassLoader(cl);
         }

      }
   }

   private static class UpgradeContext implements StageUpgrader.ExtendedContext {
      private final String library;
      private final String stageName;
      private final String stageInstanceName;
      private final int fromVersion;
      private final int toVersion;
      private final Map<Class, List<ServiceConfiguration>> registeredServices;
      private final Map extraConfigs;

      UpgradeContext(String library, String stageName, String stageInstanceName, int fromVersion, int toVersion, Map extraConfigs) {
         this.library = library;
         this.stageName = stageName;
         this.stageInstanceName = stageInstanceName;
         this.fromVersion = fromVersion;
         this.toVersion = toVersion;
         this.registeredServices = new HashMap();
         this.extraConfigs = extraConfigs;
      }

      public String getLibrary() {
         return this.library;
      }

      public String getStageName() {
         return this.stageName;
      }

      public String getStageInstance() {
         return this.stageInstanceName;
      }

      public int getFromVersion() {
         return this.fromVersion;
      }

      public int getToVersion() {
         return this.toVersion;
      }

      public void registerService(Class service, List configs) {
         this.registeredServices.put(service, configs);
      }

      public Map getExtraConfigs() {
         return Collections.unmodifiableMap(this.extraConfigs);
      }
   }
}
