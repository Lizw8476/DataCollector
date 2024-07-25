package com.streamsets.datacollector.execution.manager.slave.dagger;

import com.streamsets.datacollector.activation.ActivationModule;
import com.streamsets.datacollector.antennadoctor.AntennaDoctorModule;
import com.streamsets.datacollector.blobstore.BlobStoreModule;
import com.streamsets.datacollector.credential.CredentialStoresModule;
import com.streamsets.datacollector.execution.executor.SlaveExecutorModule;
import com.streamsets.datacollector.execution.manager.slave.SlavePipelineManager;
import com.streamsets.datacollector.execution.runner.provider.dagger.SlaveRunnerProviderModule;
import com.streamsets.datacollector.execution.snapshot.cache.dagger.SlaveCacheSnapshotStoreModule;
import com.streamsets.datacollector.execution.store.SlavePipelineStateStoreModule;
import com.streamsets.datacollector.lineage.LineageModule;
import com.streamsets.datacollector.store.SlaveAclStoreModule;
import com.streamsets.datacollector.store.SlavePipelineStoreModule;
import com.streamsets.datacollector.usagestats.StatsCollectorModule;
import dagger.Module;

@Module(
   library = true,
   complete = false,
   injects = {SlavePipelineManager.class},
   includes = {ActivationModule.class, SlavePipelineStateStoreModule.class, SlavePipelineStoreModule.class, SlaveAclStoreModule.class, SlaveExecutorModule.class, SlaveRunnerProviderModule.class, SlaveCacheSnapshotStoreModule.class, LineageModule.class, BlobStoreModule.class, CredentialStoresModule.class, StatsCollectorModule.class, AntennaDoctorModule.class}
)
public class SlavePipelineManagerModule {
}
