package com.streamsets.datacollector.main;

import com.codahale.metrics.MetricRegistry;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.metrics.MetricsModule;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import dagger.Module;
import dagger.Provides;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import javax.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Module(
   library = true,
   injects = {BuildInfo.class, RuntimeInfo.class, Configuration.class, EventListenerManager.class, UsersManager.class, UserGroupManager.class},
   includes = {MetricsModule.class}
)
public class SlaveRuntimeModule {
   private static final Logger LOG = LoggerFactory.getLogger(SlaveRuntimeModule.class);
   public static final String SDC_PROPERTY_PREFIX = "sdc";
   public static final String PIPELINE_ACCESS_CONTROL_ENABLED = "pipeline.access.control.enabled";
   public static final boolean PIPELINE_ACCESS_CONTROL_ENABLED_DEFAULT = false;
   private static List stageLibraryClassLoaders = Collections.emptyList();

   public static synchronized void setStageLibraryClassLoaders(List classLoaders) {
      stageLibraryClassLoaders = ImmutableList.copyOf(classLoaders);
   }

   @Provides
   @Singleton
   public BuildInfo provideBuildInfo() {
      return ProductBuildInfo.getDefault();
   }

   @Provides
   @Singleton
   public RuntimeInfo provideRuntimeInfo(MetricRegistry metrics) {
      RuntimeInfo info = new SlaveRuntimeInfo("sdc", metrics, stageLibraryClassLoaders);
      info.init();
      return info;
   }

   @Provides
   @Singleton
   public Configuration provideConfiguration(RuntimeInfo runtimeInfo) {
      Configuration.setFileRefsBaseDir(new File(runtimeInfo.getConfigDir()));
      Configuration conf = new Configuration();
      File configFile = new File(runtimeInfo.getConfigDir(), "sdc.properties");
      if (configFile.exists()) {
         try {
            FileReader reader = new FileReader(configFile);

            try {
               conf.load(reader);
               ((SlaveRuntimeInfo)runtimeInfo).setMasterSDCId((String)Utils.checkNotNull(conf.get("sdc.id", null), "sdc.id"));
               String remote = (String)Utils.checkNotNull(conf.get("cluster.pipeline.remote", null), "cluster.pipeline.remote");
               ((SlaveRuntimeInfo)runtimeInfo).setRemotePipeline(Boolean.valueOf(remote));
               String appAuthToken = conf.get("dpm.appAuthToken", "").trim();
               runtimeInfo.setAppAuthToken(appAuthToken);
               boolean isDPMEnabled = conf.get("dpm.enabled", false);
               runtimeInfo.setDPMEnabled(isDPMEnabled);
               String deploymentId = conf.get("dpm.remote.deployment.id", null);
               runtimeInfo.setDeploymentId(deploymentId);
               boolean aclEnabled = conf.get("pipeline.access.control.enabled", false);
               runtimeInfo.setAclEnabled(aclEnabled);
            } catch (Throwable var11) {
               try {
                  reader.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }

               throw var11;
            }

            reader.close();
         } catch (IOException var12) {
            throw new RuntimeException(var12);
         }
      } else {
         LOG.error("Error did not find sdc.properties at expected location: {}", configFile);
      }

      return conf;
   }

   @Provides
   @Singleton
   public EventListenerManager provideEventListenerManager() {
      return new EventListenerManager();
   }

   @Provides
   @Singleton
   public UsersManager provideUsersManager(RuntimeInfo runtimeInfo, Configuration configuration) {
      return RuntimeModuleUtils.provideUsersManager(runtimeInfo, configuration);
   }

   @Provides
   @Singleton
   public UserGroupManager provideUserGroupManager(UsersManager usersManager) {
      return new FileUserGroupManager(usersManager);
   }
}
