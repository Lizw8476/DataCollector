package com.streamsets.datacollector.execution.store;

import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.util.Configuration;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {PipelineStateStore.class},
   library = true,
   includes = {RuntimeModule.class}
)
public class CachePipelineStateStoreModule {
   @Provides
   @Singleton
   public PipelineStateStore providePipelineStateStore(RuntimeInfo runtimeInfo, Configuration configuration) {
      return new CachePipelineStateStore(new FilePipelineStateStore(runtimeInfo, configuration), configuration);
   }
}
