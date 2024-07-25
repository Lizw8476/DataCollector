package com.streamsets.datacollector.cluster;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.StageException;
import java.io.File;
import java.io.IOException;
import java.net.URLClassLoader;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

public interface ClusterProvider {
   void killPipeline(File var1, ApplicationState var2, PipelineConfiguration var3, PipelineConfigBean var4) throws TimeoutException, IOException, StageException;

   ClusterPipelineStatus getStatus(File var1, ApplicationState var2, PipelineConfiguration var3, PipelineConfigBean var4) throws TimeoutException, IOException, StageException;

   ApplicationState startPipeline(File var1, Map var2, PipelineConfiguration var3, PipelineConfigBean var4, StageLibraryTask var5, CredentialStoresTask var6, File var7, File var8, File var9, File var10, URLClassLoader var11, URLClassLoader var12, long var13, RuleDefinitions var15, Acl var16, InterceptorCreatorContextBuilder var17, List var18, String var19) throws TimeoutException, IOException, StageException;

   void cleanUp(ApplicationState var1, PipelineConfiguration var2, PipelineConfigBean var3) throws IOException, StageException;
}
