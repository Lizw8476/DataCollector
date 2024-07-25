package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;

@StageDef(
   version = 5,
   label = "Google Cloud Storage",
   description = "Reads from Google Cloud Storage",
   icon = "cloud-storage-logo.png",
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class},
   upgraderDef = "upgrader/GoogleCloudStorageDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_wzm_2rl_nbb",
   tags = {"GCP", "Google", "Storage", "Cloud", "Platform", "File", "FileSystem", "FS"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class GoogleCloudStorageDSource extends DSource {
   @ConfigDefBean
   public GCSOriginConfig gcsOriginConfig;

   protected Source createSource() {
      return new GoogleCloudStorageSource(this.gcsOriginConfig);
   }
}
