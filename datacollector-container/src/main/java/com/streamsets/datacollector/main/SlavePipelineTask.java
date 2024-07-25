package com.streamsets.datacollector.main;

import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.bundles.SupportBundleManager;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.http.SlaveWebServerTask;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.provisioning.ProvisioningHeartbeaterTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import javax.inject.Inject;

public class SlavePipelineTask extends PipelineTask {
   @Inject
   public SlavePipelineTask(StageLibraryTask library, PipelineStoreTask store, FragmentStoreTask fstore, Manager manager, SlaveWebServerTask slaveWebServerTask, ProvisioningHeartbeaterTask provisioningHeartbeaterTask, EventHandlerTask eventHandlerTask, LineagePublisherTask lineagePublisherTask, SupportBundleManager supportBundleManager, BlobStoreTask blobStoreTask, CredentialStoresTask credentialStoresTask, StatsCollector statsCollector, AntennaDoctor antennaDoctor) {
      super(library, store, fstore, manager, slaveWebServerTask, provisioningHeartbeaterTask, eventHandlerTask, lineagePublisherTask, supportBundleManager, blobStoreTask, credentialStoresTask, statsCollector, antennaDoctor);
   }
}
