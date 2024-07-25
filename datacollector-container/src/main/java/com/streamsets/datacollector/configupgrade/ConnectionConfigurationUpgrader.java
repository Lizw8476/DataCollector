package com.streamsets.datacollector.configupgrade;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.upgrader.YamlStageUpgraderLoader;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConnectionConfigurationUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(ConnectionConfigurationUpgrader.class);
   private static final ConnectionConfigurationUpgrader UPGRADER = new ConnectionConfigurationUpgrader() {
   };

   public static ConnectionConfigurationUpgrader get() {
      return UPGRADER;
   }

   protected ConnectionConfigurationUpgrader() {
   }

   public void upgradeIfNecessary(ConnectionDef connectionDef, ConnectionConfiguration connectionConfiguration, String connectionId, List issues) {
      ConnectionUpgradeContext upgradeContext = new ConnectionUpgradeContext(connectionConfiguration.getType(), connectionId, connectionConfiguration.getVersion(), connectionDef.version(), connectionDef.upgraderDef());
      this.upgradeIfNecessary(upgradeContext, connectionConfiguration, issues);
   }

   public void upgradeIfNecessary(StageLibraryTask libraryTask, ConnectionConfiguration connectionConfiguration, List issues) {
      ConnectionDefinition connDef = libraryTask.getConnection(connectionConfiguration.getType());
      if (connDef != null) {
         ClassLoader cl = Thread.currentThread().getContextClassLoader();

         try {
            Thread.currentThread().setContextClassLoader(connDef.getClassLoader());
            LOG.info("Upgrading connection '{}' from version '{}' to version '{}'", new Object[]{connDef.getName(), connectionConfiguration.getVersion(), connDef.getVersion()});
            ConnectionUpgradeContext upgradeContext = new ConnectionUpgradeContext(connectionConfiguration.getType(), null, connectionConfiguration.getVersion(), connDef.getVersion(), connDef.getUpgrader());
            this.upgradeIfNecessary(upgradeContext, connectionConfiguration, issues);
         } finally {
            Thread.currentThread().setContextClassLoader(cl);
         }
      }

   }

   private void upgradeIfNecessary(ConnectionUpgradeContext upgradeContext, ConnectionConfiguration connectionConfiguration, List issues) {
      Preconditions.checkArgument(issues.isEmpty(), "Given list of issues must be empty.");
      boolean upgrade = this.needsUpgrade(upgradeContext, issues);
      if (upgrade) {
         try {
            this.upgrade(upgradeContext, connectionConfiguration, issues);
         } catch (Exception var6) {
            LOG.error("Unknown exception during upgrade: " + var6, var6);
            issues.add(IssueCreator.getStage(upgradeContext.getStageName()).create(ContainerError.CONTAINER_0900, upgradeContext.getFromVersion(), upgradeContext.getToVersion(), var6.toString()));
         }
      }

   }

   private void upgrade(ConnectionUpgradeContext upgradeContext, ConnectionConfiguration connectionConfiguration, List issues) {
      try {
         StageUpgrader upgrader = (new YamlStageUpgraderLoader(connectionConfiguration.getType(), Thread.currentThread().getContextClassLoader().getResource(upgradeContext.getUpgraderDef()))).get();
         connectionConfiguration.setConfig(upgrader.upgrade(connectionConfiguration.getConfiguration(), upgradeContext));
         connectionConfiguration.setVersion(upgradeContext.toVersion);
      } catch (StageException var5) {
         issues.add(IssueCreator.getStage(upgradeContext.getStageName()).create(var5.getErrorCode(), var5.getParams()));
      }

   }

   private boolean needsUpgrade(ConnectionUpgradeContext upgradeContext, List issues) {
      return PipelineConfigurationUpgrader.needsUpgrade(upgradeContext.getToVersion(), upgradeContext.getFromVersion(), IssueCreator.getStage(upgradeContext.getStageName()), issues);
   }

   private static class ConnectionUpgradeContext implements StageUpgrader.Context {
      private final String type;
      private final String connectionId;
      private final int fromVersion;
      private final int toVersion;
      private final String upgraderDef;

      public ConnectionUpgradeContext(String type, String connectionId, int fromVersion, int toVersion, String upgraderDef) {
         this.type = type;
         this.connectionId = connectionId;
         this.fromVersion = fromVersion;
         this.toVersion = toVersion;
         this.upgraderDef = upgraderDef;
      }

      public String getLibrary() {
         return "";
      }

      public String getStageName() {
         return "Connection " + this.type;
      }

      public String getStageInstance() {
         return this.connectionId != null ? this.getStageName() + " " + this.connectionId : this.getStageName();
      }

      public int getFromVersion() {
         return this.fromVersion;
      }

      public int getToVersion() {
         return this.toVersion;
      }

      public String getUpgraderDef() {
         return this.upgraderDef;
      }

      public void registerService(Class service, List configs) {
      }
   }
}
