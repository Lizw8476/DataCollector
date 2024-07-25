package com.streamsets.datacollector.execution.store;

import com.streamsets.datacollector.execution.PipelineStateStore;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {PipelineStateStore.class},
   library = true
)
public class SlavePipelineStateStoreModule {
   @Provides
   @Singleton
   public PipelineStateStore providePipelineStateStore() {
      return new SlavePipelineStateStore();
   }
}
