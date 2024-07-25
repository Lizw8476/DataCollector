package com.streamsets.datacollector.main;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.bundles.SupportBundleManager;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.http.DataCollectorWebServerTask;
import com.streamsets.datacollector.http.WebServerTask;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.provisioning.ProvisioningHeartbeaterTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.CompositeTask;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.usagestats.StatsCollector;
import javax.inject.Inject;

public class PipelineTask extends CompositeTask {
   private final Manager manager;
   private final PipelineStoreTask pipelineStoreTask;
   private final FragmentStoreTask fragmentStoreTask;
   private final StageLibraryTask stageLibraryTask;
   private final BlobStoreTask blobStoreTask;
   private final WebServerTask webServerTask;
   private final LineagePublisherTask lineagePublisherTask;
   private final SupportBundleManager supportBundleManager;
   private final CredentialStoresTask credentialStoresTask;
   private final AntennaDoctor antennaDoctor;

   @Inject
   public PipelineTask(StageLibraryTask library, PipelineStoreTask store, FragmentStoreTask fstore, Manager manager, DataCollectorWebServerTask webServerTask, ProvisioningHeartbeaterTask provisioningHeartbeaterTask, EventHandlerTask eventHandlerTask, LineagePublisherTask lineagePublisherTask, SupportBundleManager supportBundleManager, BlobStoreTask blobStoreTask, CredentialStoresTask credentialStoresTask, StatsCollector statsCollectorTask, AntennaDoctor antennaDoctor) {
      super("pipelineNode", ImmutableList.of(
              library,
              lineagePublisherTask,
              credentialStoresTask,
              blobStoreTask,
              store,
              fstore,
              webServerTask,
              provisioningHeartbeaterTask,
              eventHandlerTask,
              statsCollectorTask,
              manager,
              supportBundleManager,
              antennaDoctor), true);
      this.webServerTask = webServerTask;
      this.stageLibraryTask = library;
      this.pipelineStoreTask = store;
      this.fragmentStoreTask = fstore;
      this.blobStoreTask = blobStoreTask;
      this.manager = manager;
      this.lineagePublisherTask = lineagePublisherTask;
      this.supportBundleManager = supportBundleManager;
      this.credentialStoresTask = credentialStoresTask;
      this.antennaDoctor = antennaDoctor;
   }

   public Manager getManager() {
      return this.manager;
   }

   public PipelineStoreTask getPipelineStoreTask() {
      return this.pipelineStoreTask;
   }
   public FragmentStoreTask getFragmentStoreTask() {
      return this.fragmentStoreTask;
   }

   public StageLibraryTask getStageLibraryTask() {
      return this.stageLibraryTask;
   }

   public WebServerTask getWebServerTask() {
      return this.webServerTask;
   }

   public LineagePublisherTask getLineagePublisherTask() {
      return this.lineagePublisherTask;
   }

   public SupportBundleManager getSupportBundleManager() {
      return this.supportBundleManager;
   }

   public BlobStoreTask getBlobStoreTask() {
      return this.blobStoreTask;
   }

   public CredentialStoresTask getCredentialStoresTask() {
      return this.credentialStoresTask;
   }

   public AntennaDoctor getAntennaDoctor() {
      return this.antennaDoctor;
   }
}
