package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.net.URL;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SelectorStageUpgrader implements StageUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(SelectorStageUpgrader.class);
   private StageUpgrader legacyUpgrader;
   private YamlStageUpgrader yamlUpgrader;

   public SelectorStageUpgrader(String stageName, StageUpgrader legacyUpgrader, URL yamlResource) {
      this.legacyUpgrader = legacyUpgrader;
      if (yamlResource != null) {
         this.yamlUpgrader = (new YamlStageUpgraderLoader(stageName, yamlResource)).get();
      }

   }

   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      boolean hasYamlUpgrades = this.yamlUpgrader != null && this.yamlUpgrader.getMinimumConfigVersionHandled() != -1 && this.yamlUpgrader.getMinimumConfigVersionHandled() < context.getToVersion();
      int fromYamlVersion;
      MutableVersionRangeContextWrapper yamlContext;
      if (this.legacyUpgrader != null) {
         fromYamlVersion = hasYamlUpgrades ? this.yamlUpgrader.getMinimumConfigVersionHandled() : context.getToVersion();
         if (fromYamlVersion > context.getFromVersion()) {
            LOG.debug("Running legacy upgrader to upgrade '{}' stage from '{}' version to '{}' version", new Object[]{context.getStageName(), context.getFromVersion(), fromYamlVersion});
            yamlContext = new MutableVersionRangeContextWrapper(context);
            yamlContext.setToVersion(fromYamlVersion);
            configs = this.legacyUpgrader.upgrade(configs, yamlContext);
         }
      }

      if (hasYamlUpgrades) {
         fromYamlVersion = Math.max(context.getFromVersion(), this.yamlUpgrader.getMinimumConfigVersionHandled());
         yamlContext = new MutableVersionRangeContextWrapper(context);
         yamlContext.setFromVersion(fromYamlVersion);
         LOG.debug("Running YAML upgrader to upgrade '{}' stage from '{}' version to '{}' version", new Object[]{yamlContext.getStageInstance(), yamlContext.getFromVersion(), yamlContext.getToVersion()});
         configs = this.yamlUpgrader.upgrade(configs, yamlContext);
      }

      return configs;
   }

   public static SelectorStageUpgrader createTestInstanceForStageClass(Class stageClass) {
      StageDef stageDef = (StageDef)stageClass.getAnnotation(StageDef.class);

      try {
         return new SelectorStageUpgrader("testStage", (StageUpgrader)stageDef.upgrader().newInstance(), stageClass.getClassLoader().getResource(stageDef.upgraderDef()));
      } catch (IllegalAccessException | InstantiationException var3) {
         throw new RuntimeException(var3);
      }
   }

   static class MutableVersionRangeContextWrapper implements StageUpgrader.Context {
      private StageUpgrader.Context context;
      private int toVersion;
      private int fromVersion;

      MutableVersionRangeContextWrapper(StageUpgrader.Context context) {
         this.context = context;
         this.fromVersion = context.getFromVersion();
         this.toVersion = context.getToVersion();
      }

      public String getLibrary() {
         return this.context.getLibrary();
      }

      public String getStageName() {
         return this.context.getStageName();
      }

      public String getStageInstance() {
         return this.context.getStageInstance();
      }

      public int getFromVersion() {
         return this.fromVersion;
      }

      public void setFromVersion(int fromVersion) {
         if (fromVersion > 0) {
            this.fromVersion = fromVersion;
         }

      }

      public int getToVersion() {
         return this.toVersion;
      }

      public void setToVersion(int toVersion) {
         this.toVersion = toVersion;
      }

      public void registerService(Class aClass, List list) {
         this.context.registerService(aClass, list);
      }
   }
}
