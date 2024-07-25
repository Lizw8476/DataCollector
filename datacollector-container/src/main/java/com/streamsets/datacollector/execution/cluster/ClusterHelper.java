package com.streamsets.datacollector.execution.cluster;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.cluster.ApplicationState;
import com.streamsets.datacollector.cluster.ClusterPipelineStatus;
import com.streamsets.datacollector.cluster.ClusterProvider;
import com.streamsets.datacollector.cluster.ClusterProviderSelector;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.SystemProcessFactory;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.net.URLClassLoader;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

public class ClusterHelper {
   private final SystemProcessFactory systemProcessFactory;
   private final ClusterProvider clusterProvider;
   private final File tempDir;
   private URLClassLoader apiCL;
   private URLClassLoader containerCL;
   private Configuration configuration;

   public ClusterHelper(RuntimeInfo runtimeInfo, SecurityConfiguration securityConfiguration, File tempDir, Configuration conf, StageLibraryTask stageLibraryTask) {
      this(runtimeInfo, new SystemProcessFactory(), new ClusterProviderSelector(runtimeInfo, securityConfiguration, conf, stageLibraryTask), tempDir, null, null, securityConfiguration);
   }

   @VisibleForTesting
   public ClusterHelper(RuntimeInfo runtimeInfo, SystemProcessFactory systemProcessFactory, ClusterProvider clusterProvider, File tempDir, URLClassLoader apiCL, URLClassLoader containerCL, SecurityConfiguration securityConfiguration) {
      this.systemProcessFactory = systemProcessFactory;
      this.clusterProvider = clusterProvider;
      this.tempDir = tempDir;
      if (containerCL == null && this.getClass().getClassLoader() instanceof URLClassLoader) {
         this.containerCL = (URLClassLoader)this.getClass().getClassLoader();
      } else {
         this.containerCL = containerCL;
      }

      if (apiCL == null && this.getClass().getClassLoader() instanceof URLClassLoader) {
         this.apiCL = (URLClassLoader)this.containerCL.getParent();
      } else {
         this.apiCL = apiCL;
      }

      Utils.checkState(tempDir.isDirectory(), errorString("Temp directory does not exist: {}", tempDir));
   }

   public ApplicationState submit(PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, File etcDir, File resourcesDir, File staticWebDir, File bootstrapDir, Map sourceInfo, long timeout, RuleDefinitions ruleDefinitions, Acl acl, InterceptorCreatorContextBuilder interceptorCreatorContextBuilder, List blobStoreResources, String user) throws TimeoutException, IOException, StageException {
      return this.clusterProvider.startPipeline(this.tempDir, sourceInfo, pipelineConfiguration, pipelineConfigBean, stageLibrary, credentialStoresTask, etcDir, resourcesDir, staticWebDir, bootstrapDir, this.apiCL, this.containerCL, timeout, ruleDefinitions, acl, interceptorCreatorContextBuilder, blobStoreResources, user);
   }

   public void kill(ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException, StageException {
      this.clusterProvider.killPipeline(this.tempDir, applicationState, pipelineConfiguration, pipelineConfigBean);
   }

   public void cleanUp(ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws IOException, StageException {
      this.clusterProvider.cleanUp(applicationState, pipelineConfiguration, pipelineConfigBean);
   }

   public ClusterPipelineStatus getStatus(ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException, StageException {
      return this.clusterProvider.getStatus(this.tempDir, applicationState, pipelineConfiguration, pipelineConfigBean);
   }

   private static String errorString(String template, Object... args) {
      return Utils.format("ERROR: " + template, args);
   }
}
