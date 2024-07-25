package com.streamsets.datacollector.store;

import com.streamsets.datacollector.activation.ActivationModule;
import com.streamsets.datacollector.credential.CredentialStoresModule;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.execution.executor.ExecutorModule;
import com.streamsets.datacollector.execution.store.CachePipelineStateStoreModule;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.stagelibrary.StageLibraryModule;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.impl.CacheFragmentStoreTask;
import com.streamsets.datacollector.store.impl.CachePipelineStoreTask;
import com.streamsets.datacollector.store.impl.FileFragmentStoreTask;
import com.streamsets.datacollector.store.impl.FilePipelineStoreTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.usagestats.StatsCollectorModule;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.LockCacheModule;
import com.streamsets.datacollector.util.credential.PipelineCredentialHandler;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
        injects = {PipelineStoreTask.class, FragmentStoreTask.class},
//        injects = {PipelineStoreTask.class},
   library = true,
   includes = {ActivationModule.class, RuntimeModule.class, ExecutorModule.class, StageLibraryModule.class, CachePipelineStateStoreModule.class, LockCacheModule.class, CredentialStoresModule.class, StatsCollectorModule.class}
)
public class CachePipelineStoreModule {
   @Provides
   public PipelineCredentialHandler provideEncryptingPipelineCredentialsHandler(StageLibraryTask stageLibraryTask, CredentialStoresTask credentialStoresTask, Configuration configuration) {
      return PipelineCredentialHandler.getEncrypter(stageLibraryTask, credentialStoresTask, configuration);
   }

   @Provides
   @Singleton
   public PipelineStoreTask provideStore(FilePipelineStoreTask store, LockCache lockCache, StatsCollector statsCollector) {
      return new StatsCollectorPipelineStoreTask(new CachePipelineStoreTask(store, lockCache), statsCollector);
   }

   @Provides
   @Singleton
   public FragmentStoreTask provideFragmentStore(FileFragmentStoreTask store, LockCache lockCache, StatsCollector statsCollector) {
      return new StatsCollectorFragmentStoreTask(new CacheFragmentStoreTask(store, lockCache), statsCollector);
   }
}
