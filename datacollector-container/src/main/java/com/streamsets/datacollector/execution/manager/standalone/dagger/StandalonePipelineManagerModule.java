package com.streamsets.datacollector.execution.manager.standalone.dagger;

import com.streamsets.datacollector.activation.ActivationModule;
import com.streamsets.datacollector.antennadoctor.AntennaDoctorModule;
import com.streamsets.datacollector.blobstore.BlobStoreModule;
import com.streamsets.datacollector.bundles.SupportBundleModule;
import com.streamsets.datacollector.execution.executor.ExecutorModule;
import com.streamsets.datacollector.execution.manager.standalone.StandaloneAndClusterPipelineManager;
import com.streamsets.datacollector.execution.preview.common.dagger.PreviewerProviderModule;
import com.streamsets.datacollector.execution.runner.provider.dagger.StandaloneAndClusterRunnerProviderModule;
import com.streamsets.datacollector.execution.snapshot.cache.dagger.CacheSnapshotStoreModule;
import com.streamsets.datacollector.execution.store.CachePipelineStateStoreModule;
import com.streamsets.datacollector.lineage.LineageModule;
import com.streamsets.datacollector.runner.explorer.dagger.ExplorerServiceModule;
import com.streamsets.datacollector.store.CacheAclStoreModule;
import com.streamsets.datacollector.store.CachePipelineStoreModule;
import com.streamsets.datacollector.usagestats.StatsCollectorModule;
import dagger.Module;

@Module(
   library = true,
        complete = false,
   injects = {StandaloneAndClusterPipelineManager.class},
   includes = {ActivationModule.class, CachePipelineStateStoreModule.class, CachePipelineStoreModule.class, CacheAclStoreModule.class, ExecutorModule.class, PreviewerProviderModule.class, StandaloneAndClusterRunnerProviderModule.class, CacheSnapshotStoreModule.class, AntennaDoctorModule.class, SupportBundleModule.class, BlobStoreModule.class, LineageModule.class, StatsCollectorModule.class, ExplorerServiceModule.class}
)
public class StandalonePipelineManagerModule {
}
