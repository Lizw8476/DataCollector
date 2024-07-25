package com.streamsets.pipeline.stage.cloudstorage.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;

@StageDef(
   version = 4,
   label = "Google Cloud Storage",
   description = "Writes to google cloud storage.",
   icon = "cloud-storage-logo.png",
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class},
   upgraderDef = "upgrader/GoogleCloudStorageDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_vn4_nrl_nbb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class GoogleCloudStorageDTarget extends DTarget {
   @ConfigDefBean
   public GCSTargetConfig gcsTargetConfig;

   protected Target createTarget() {
      return new GoogleCloudStorageTarget(this.gcsTargetConfig);
   }
}
