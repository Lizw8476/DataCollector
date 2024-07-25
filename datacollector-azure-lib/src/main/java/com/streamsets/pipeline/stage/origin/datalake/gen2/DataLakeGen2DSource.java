package com.streamsets.pipeline.stage.origin.datalake.gen2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirConfigBean;

@StageDef(
   version = 8,
   label = "Azure Data Lake Storage Gen2 (Legacy)",
   description = "Reads data from Azure Data Lake Storage Gen2 using HDFS implementation",
   icon = "data-lake-store-gen2.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   upgrader = DataLakeGen2SourceUpgrader.class,
   upgraderDef = "upgrader/DataLakeGen2DSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_sh1_d45_rhb",
   tags = {"Azure", "Microsoft", "ADLS", "ADLS2", "Gen2", "Data", "Lake", "Storage", "Hadoop", "HDFS", "Distributed", "FileSystem", "FS", "File"}
)
@ConfigGroups(DataLakeGen2SourceGroups.class)
@HideConfigs({"dataLakeGen2SourceConfigBean.hdfsUri", "dataLakeGen2SourceConfigBean.hdfsUser", "dataLakeGen2SourceConfigBean.hdfsKerberos", "dataLakeGen2SourceConfigBean.hdfsConfDir", "dataLakeGen2SourceConfigBean.hdfsConfigs", "conf.allowLateDirectory", "conf.dataFormatConfig.verifyChecksum", "conf.dataFormatConfig.avroSchemaSource", "conf.dataFormatConfig.avroSchema", "conf.dataFormatConfig.schemaRegistryUrls", "conf.dataFormatConfig.schemaLookupMode", "conf.dataFormatConfig.subject", "conf.dataFormatConfig.schemaId"})
@GenerateResourceBundle
public class DataLakeGen2DSource extends DPushSource {
   @ConfigDefBean
   public DataLakeGen2SourceConfigBean dataLakeGen2SourceConfigBean;
   @ConfigDefBean
   public SpoolDirConfigBean conf;

   protected PushSource createPushSource() {
      if (this.conf.dataFormat == DataFormat.AVRO) {
         this.conf.dataFormatConfig.avroSchemaSource = OriginAvroSchemaSource.SOURCE;
      }

      return new DataLakeGen2Source(this.conf, this.dataLakeGen2SourceConfigBean);
   }
}
