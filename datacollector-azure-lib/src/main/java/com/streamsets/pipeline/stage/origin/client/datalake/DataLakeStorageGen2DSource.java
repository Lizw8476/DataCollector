package com.streamsets.pipeline.stage.origin.client.datalake;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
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
   label = "Azure Data Lake Storage Gen2",
   description = "Reads data from Azure Data Lake Storage Gen2",
   icon = "client-data-lake-gen2.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   upgraderDef = "upgrader/DataLakeStorageGen2DSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_a1d_gn2_zwb",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,DELIMITED,EXCEL,JSON,LOG,PARQUET,PROTOBUF,SDC_JSON,TEXT,WHOLE_FILE,XML"
)}
)},
   tags = {"Azure", "Microsoft", "ADLS", "ADLS2", "Gen2", "Data", "Lake", "Storage"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.connection.secureConnection", "conf.postProcessingConfig.postProcessContainer", "conf.errorConfig.errorContainer"})
@GenerateResourceBundle
public class DataLakeStorageGen2DSource extends DPushSource {
   @ConfigDefBean
   public DataLakeStorageGen2ClientSourceConfigBean conf;

   protected PushSource createPushSource() {
      return new SpoolerClientSource(this.conf);
   }
}
