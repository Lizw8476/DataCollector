package com.streamsets.datacollector.bundles;

import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.Provides;
import javax.inject.Named;
import javax.inject.Singleton;

@Module(
   injects = {SupportBundleManager.class},
   library = true,
   complete = false
)
public class SupportBundleModule {
   @Provides
   @Singleton
   public SupportBundleManager provideSupportBundleManager(@Named("supportBundleExecutor") SafeScheduledExecutorService executor, Configuration configuration, PipelineStoreTask pipelineStoreTask, FragmentStoreTask fragmentStoreTask, PipelineStateStore pipelineStateStore, SnapshotStore snapshotStore, BlobStoreTask blobStore, RuntimeInfo runtimeInfo, BuildInfo buildInfo, StatsCollector statsCollector) {
      return new SupportBundleManager(executor, configuration, pipelineStoreTask, fragmentStoreTask, pipelineStateStore, snapshotStore, blobStore, runtimeInfo, buildInfo, statsCollector);
   }
}
