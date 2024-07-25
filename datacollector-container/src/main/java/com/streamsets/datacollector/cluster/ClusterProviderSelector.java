package com.streamsets.datacollector.cluster;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import java.io.File;
import java.io.IOException;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

public class ClusterProviderSelector implements ClusterProvider {
   private final RuntimeInfo runtimeInfo;
   private final SecurityConfiguration securityConfiguration;
   private final Configuration configuration;
   private final StageLibraryTask stageLibraryTask;

   public ClusterProviderSelector(RuntimeInfo runtimeInfo, SecurityConfiguration securityConfiguration, Configuration configuration, StageLibraryTask stageLibraryTask) {
      this.runtimeInfo = runtimeInfo;
      this.securityConfiguration = securityConfiguration;
      this.configuration = configuration;
      this.stageLibraryTask = stageLibraryTask;
   }

   ClusterProvider getProvider(PipelineConfiguration pipelineConfiguration) {
      ExecutionMode executionMode = PipelineBeanCreator.get().getExecutionMode(pipelineConfiguration, new ArrayList());
      switch (executionMode) {
         case CLUSTER_BATCH:
         case CLUSTER_YARN_STREAMING:
            return new ShellClusterProvider(this.runtimeInfo, this.securityConfiguration, this.configuration, this.stageLibraryTask);
         case EMR_BATCH:
            return new EmrClusterProvider(this.runtimeInfo, this.securityConfiguration, this.configuration, this.stageLibraryTask);
         default:
            throw new IllegalArgumentException(String.format("Unexpected executionMode '%s'", executionMode));
      }
   }

   public void killPipeline(File tempDir, ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException, StageException {
      this.getProvider(pipelineConfiguration).killPipeline(tempDir, applicationState, pipelineConfiguration, pipelineConfigBean);
   }

   public ClusterPipelineStatus getStatus(File tempDir, ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws TimeoutException, IOException, StageException {
      return this.getProvider(pipelineConfiguration).getStatus(tempDir, applicationState, pipelineConfiguration, pipelineConfigBean);
   }

   public ApplicationState startPipeline(File tempDir, Map sourceInfo, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, File etcDir, File resourcesDir, File staticWebDir, File bootstrapDir, URLClassLoader apiCL, URLClassLoader containerCL, long timeToWaitForFailure, RuleDefinitions ruleDefinitions, Acl acl, InterceptorCreatorContextBuilder interceptorCreatorContextBuilder, List blobStoreResources, String user) throws TimeoutException, IOException, StageException {
      return this.getProvider(pipelineConfiguration).startPipeline(tempDir, sourceInfo, pipelineConfiguration, pipelineConfigBean, stageLibrary, credentialStoresTask, etcDir, resourcesDir, staticWebDir, bootstrapDir, apiCL, containerCL, timeToWaitForFailure, ruleDefinitions, acl, interceptorCreatorContextBuilder, blobStoreResources, user);
   }

   public void cleanUp(ApplicationState applicationState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) throws IOException, StageException {
      this.getProvider(pipelineConfiguration).cleanUp(applicationState, pipelineConfiguration, pipelineConfigBean);
   }
}
