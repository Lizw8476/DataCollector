package com.streamsets.pipeline.stage.origin.client.blob;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientSource;
import com.streamsets.pipeline.stage.origin.client.Groups;

@StageDef(
   version = 2,
   label = "Azure Blob Storage",
   description = "Reads data from Azure Blob Storage",
   icon = "blob-storage.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   upgraderDef = "upgrader/BlobStorageDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_usb_1n2_zwb",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,EXCEL,JSON,LOG,PARQUET,PROTOBUF,SDC_JSON,TEXT,WHOLE_FILE,XML"
)}
)},
   tags = {"Azure", "Microsoft", "BLOB", "Storage"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class BlobStorageDSource extends DPushSource {
   @ConfigDefBean
   public BlobStorageClientSourceConfigBean conf;

   protected PushSource createPushSource() {
      return new SpoolerClientSource(this.conf);
   }
}
