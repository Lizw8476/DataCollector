package com.streamsets.datacollector.main;

import com.streamsets.datacollector.activation.ActivationOverrideModule;
import com.streamsets.datacollector.event.handler.dagger.EventHandlerModule;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.manager.standalone.StandaloneAndClusterPipelineManager;
import com.streamsets.datacollector.execution.manager.standalone.dagger.StandalonePipelineManagerModule;
import com.streamsets.datacollector.http.WebServerModule;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.task.TaskWrapper;
import com.streamsets.datacollector.util.Configuration;
import dagger.Module;
import dagger.ObjectGraph;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {TaskWrapper.class, RuntimeInfo.class, Configuration.class, PipelineStoreTask.class, FragmentStoreTask.class, LogConfigurator.class, BuildInfo.class},
   library = true,
   complete = false
)
public class MainStandalonePipelineManagerModule {
   private final ObjectGraph objectGraph;

   public MainStandalonePipelineManagerModule() {
      ObjectGraph objectGraph = ObjectGraph.create(new Object[]{StandalonePipelineManagerModule.class});
      Manager m = new StandaloneAndClusterPipelineManager(objectGraph);
      this.objectGraph = objectGraph.plus(new Object[]{new ActivationOverrideModule(objectGraph), new WebServerModule(m), EventHandlerModule.class, PipelineTaskModule.class});
   }

   @Provides
   @Singleton
   public Task providePipelineTask(PipelineTask agent) {
      return agent;
   }

   @Provides
   @Singleton
   public PipelineTask providePipelineTask() {
      return (PipelineTask)this.objectGraph.get(PipelineTask.class);
   }

   @Provides
   @Singleton
   public RuntimeInfo provideRuntimeInfo() {
      return (RuntimeInfo)this.objectGraph.get(RuntimeInfo.class);
   }

   @Provides
   @Singleton
   public PipelineStoreTask providePipelineStoreTask() {
      return this.objectGraph.get(PipelineStoreTask.class);
   }

   @Provides
   @Singleton
   public FragmentStoreTask provideFragmentStoreTask() {
      return this.objectGraph.get(FragmentStoreTask.class);
   }

   @Provides
   @Singleton
   public BuildInfo provideBuildInfo() {
      return (BuildInfo)this.objectGraph.get(BuildInfo.class);
   }

   @Provides
   @Singleton
   public Configuration provideConfiguration() {
      return (Configuration)this.objectGraph.get(Configuration.class);
   }
}
