package com.streamsets.datacollector.main;

import com.streamsets.datacollector.activation.ActivationOverrideModule;
import com.streamsets.datacollector.event.handler.dagger.EventHandlerModule;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.manager.slave.SlavePipelineManager;
import com.streamsets.datacollector.execution.manager.slave.dagger.SlavePipelineManagerModule;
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
   injects = {TaskWrapper.class, LogConfigurator.class, RuntimeInfo.class, BuildInfo.class, Configuration.class, PipelineStoreTask.class},
   library = true,
   complete = false
)
public class MainSlavePipelineManagerModule {
   private final ObjectGraph objectGraph;

   public MainSlavePipelineManagerModule() {
      ObjectGraph objectGraph = ObjectGraph.create(new Object[]{SlavePipelineManagerModule.class});
      Manager m = new SlavePipelineManager(objectGraph);
      this.objectGraph = objectGraph.plus(new Object[]{new ActivationOverrideModule(objectGraph), new WebServerModule(m), EventHandlerModule.class, SlavePipelineTaskModule.class});
   }

   @Provides
   @Singleton
   public Task providePipelineTask(SlavePipelineTask agent) {
      return agent;
   }

   @Provides
   @Singleton
   public SlavePipelineTask providePipelineTask() {
      return (SlavePipelineTask)this.objectGraph.get(SlavePipelineTask.class);
   }

   @Provides
   @Singleton
   public RuntimeInfo provideRuntimeInfo() {
      return (RuntimeInfo)this.objectGraph.get(RuntimeInfo.class);
   }

   @Provides
   @Singleton
   public PipelineStoreTask providePipelineStoreTask() {
      return (PipelineStoreTask)this.objectGraph.get(PipelineStoreTask.class);
   }

   @Provides
   @Singleton
   public FragmentStoreTask provideFragmentStoreTask() {
      return (FragmentStoreTask)this.objectGraph.get(FragmentStoreTask.class);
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
