package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.stage.destination.client.Groups;

@StageDef(
   version = 1,
   label = "Azure Blob Storage",
   description = "Writes data to Azure Blob Storage",
   icon = "blob-storage.png",
   execution = {ExecutionMode.STANDALONE},
   producesEvents = true,
   onlineHelpRefUrl = "index.html?contextID=task_fxz_rwy_41c",
   services = {@ServiceDependency(
   service = DataFormatGeneratorService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,EXCEL,JSON,LOG,PARQUET,PROTOBUF,SDC_JSON,TEXT,WHOLE_FILE,XML"
)}
)},
   tags = {"Azure", "Microsoft", "BLOB", "Storage"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class BlobStorageDTarget extends DTarget {
   @ConfigDefBean
   public BlobStorageTargetConfigBean config;

   protected Target createTarget() {
      return new BlobStorageTarget(this.config);
   }
}
