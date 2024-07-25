package com.streamsets.datacollector.main;

import com.codahale.metrics.MetricRegistry;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.http.WebServerTask;
import com.streamsets.datacollector.metrics.MetricsModule;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import dagger.Module;
import dagger.Provides;
import java.io.File;
import java.util.Collections;
import java.util.List;
import javax.inject.Singleton;

import static com.streamsets.datacollector.http.WebServerTask.*;

@Module(
   library = true,
   injects = {BuildInfo.class, RuntimeInfo.class, Configuration.class, EventListenerManager.class, UsersManager.class, UserGroupManager.class},
   includes = {MetricsModule.class}
)
public class RuntimeModule {
   private static String productName = "sdc";
   private static String propertyPrefix = "sdc";
   private static File baseDir = null;
   public static final String SDC_PROPERTY_PREFIX = "sdc";
   public static final String PIPELINE_EXECUTION_MODE_KEY = "pipeline.execution.mode";
   private static List stageLibraryClassLoaders = Collections.emptyList();
   private static final String STAGE_CONFIG_PREFIX = "stage.conf_";

   public static synchronized void setStageLibraryClassLoaders(List classLoaders) {
      stageLibraryClassLoaders = ImmutableList.copyOf(classLoaders);
   }

   public static synchronized void setProductName(String productName) {
      RuntimeModule.productName = productName;
   }

   public static String getProductName() {
      return productName;
   }

   public static synchronized void setPropertyPrefix(String propertyPrefix) {
      RuntimeModule.propertyPrefix = propertyPrefix;
   }

   public static synchronized void setBaseDir(File baseDir) {
      RuntimeModule.baseDir = baseDir;
   }

   @Provides
   @Singleton
   public BuildInfo provideBuildInfo() {
      return new ProductBuildInfo(productName);
   }

   @Provides
   @Singleton
   public RuntimeInfo provideRuntimeInfo(MetricRegistry metrics) {
      RuntimeInfo info = new StandaloneRuntimeInfo(productName, propertyPrefix, metrics, stageLibraryClassLoaders, baseDir);
      info.init();
      return info;
   }

   @Provides
   @Singleton
   public Configuration provideConfiguration(RuntimeInfo runtimeInfo) {
      Configuration.setFileRefsBaseDir(new File(runtimeInfo.getConfigDir()));
      Configuration.setFileRefsResourcesDir(new File(runtimeInfo.getResourcesDir()));
      Configuration conf = new Configuration();
      RuntimeInfo.loadOrReloadConfigs(runtimeInfo, conf);
      int maxRunners = conf.get("pipeline.max.runners.count", 50);
      conf.set("stage.conf_pipeline.max.runners.count", maxRunners);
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
   public UserGroupManager provideUserGroupManager(Configuration configuration, UsersManager usersManager) {
      String loginModule = configuration.get(HTTP_AUTHENTICATION_LOGIN_MODULE, HTTP_AUTHENTICATION_LOGIN_MODULE_DEFAULT);
      switch (loginModule) {
         case FILE:
            return new FileUserGroupManager(usersManager);
         case LDAP:
            return new LdapUserGroupManager();
         default:
            throw new RuntimeException(Utils.format("Invalid Authentication Login Module '{}', must be one of '{}'", new Object[]{loginModule, WebServerTask.LOGIN_MODULES}));
      }
   }
}
