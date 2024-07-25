package com.streamsets.datacollector.execution.runner.provider;

import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.execution.runner.slave.dagger.SlaveRunnerModule;
import com.streamsets.datacollector.execution.runner.standalone.dagger.StandaloneRunnerInjectorModule;
import com.streamsets.pipeline.api.ExecutionMode;
import dagger.ObjectGraph;
import javax.inject.Inject;

public class SlaveRunnerProviderImpl implements RunnerProvider {
   public Runner createRunner(String name, String rev, ObjectGraph objectGraph, ExecutionMode executionMode) {
      objectGraph = objectGraph.plus(new Object[]{StandaloneRunnerInjectorModule.class});
      ObjectGraph plus = objectGraph.plus(new Object[]{new SlaveRunnerModule(name, rev, objectGraph)});
      return (Runner)plus.get(Runner.class);
   }
}
