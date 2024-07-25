package com.streamsets.datacollector.execution.runner.provider;

import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.execution.runner.cluster.dagger.ClusterRunnerInjectorModule;
import com.streamsets.datacollector.execution.runner.cluster.dagger.ClusterRunnerModule;
import com.streamsets.datacollector.execution.runner.edge.dagger.EdgeRunnerInjectorModule;
import com.streamsets.datacollector.execution.runner.edge.dagger.EdgeRunnerModule;
import com.streamsets.datacollector.execution.runner.standalone.dagger.StandaloneRunnerInjectorModule;
import com.streamsets.datacollector.execution.runner.standalone.dagger.StandaloneRunnerModule;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import dagger.ObjectGraph;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StandaloneAndClusterRunnerProviderImpl implements RunnerProvider {
   private static final Logger LOG = LoggerFactory.getLogger(StandaloneAndClusterRunnerProviderImpl.class);
   @Inject
   public StandaloneAndClusterRunnerProviderImpl() {
   }

   public Runner createRunner(String name, String rev, ObjectGraph objectGraph, ExecutionMode executionMode) {
      List modules = new ArrayList();
      LOG.info(Utils.format("Pipeline execution mode is: {} ", new Object[]{executionMode}));
      switch (executionMode) {
         case CLUSTER:
         case CLUSTER_BATCH:
         case CLUSTER_YARN_STREAMING:
         case EMR_BATCH:
            objectGraph = objectGraph.plus(new Object[]{ClusterRunnerInjectorModule.class});
            modules.add(new ClusterRunnerModule(name, rev, objectGraph));
            break;
         case STANDALONE:
            objectGraph = objectGraph.plus(new Object[]{StandaloneRunnerInjectorModule.class});
            modules.add(new StandaloneRunnerModule(name, rev, objectGraph));
            break;
         case EDGE:
            objectGraph = objectGraph.plus(new Object[]{EdgeRunnerInjectorModule.class});
            modules.add(new EdgeRunnerModule(name, rev, objectGraph));
            break;
         default:
            throw new IllegalArgumentException(Utils.format("Invalid execution mode '{}'", new Object[]{executionMode}));
      }

      ObjectGraph plus = objectGraph.plus(modules.toArray());
      return (Runner)plus.get(Runner.class);
   }
}
