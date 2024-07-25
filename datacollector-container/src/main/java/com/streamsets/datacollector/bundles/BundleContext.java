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

public interface BundleContext {
   Configuration getConfiguration();

   BuildInfo getBuildInfo();

   RuntimeInfo getRuntimeInfo();

   PipelineStoreTask getPipelineStore();

   FragmentStoreTask getFragmentStore();

   PipelineStateStore getPipelineStateStore();

   SnapshotStore getSnapshotStore();

   BlobStoreTask getBlobStore();

   StatsCollector getStatsCollector();
}
