package com.streamsets.pipeline.stage.origin.datalake.gen1;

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
import com.streamsets.pipeline.stage.conf.DataLakeSourceGroups;

/** @deprecated */
@StageDef(
   version = 7,
   label = "Azure Data Lake Storage Gen1",
   description = "Reads data from Azure Data Lake Storage Gen1",
   icon = "data-lake-store-gen1.png",
   beta = true,
   producesEvents = true,
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   upgraderDef = "upgrader/DataLakeDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_t13_ht5_5hb",
   tags = {"Azure", "Microsoft", "ADLS", "ADLS1", "Gen1", "Data", "Lake", "Storage"}
)
@ConfigGroups(DataLakeSourceGroups.class)
@HideConfigs({"dataLakeConfig.hdfsUri", "dataLakeConfig.hdfsUser", "dataLakeConfig.hdfsKerberos", "dataLakeConfig.hdfsConfDir", "dataLakeConfig.hdfsConfigs", "spoolDirConfig.allowLateDirectory", "spoolDirConfig.dataFormatConfig.verifyChecksum", "spoolDirConfig.dataFormatConfig.avroSchemaSource", "spoolDirConfig.dataFormatConfig.avroSchema", "spoolDirConfig.dataFormatConfig.schemaRegistryUrls", "spoolDirConfig.dataFormatConfig.schemaLookupMode", "spoolDirConfig.dataFormatConfig.subject", "spoolDirConfig.dataFormatConfig.schemaId"})
@Deprecated
@GenerateResourceBundle
public class DataLakeDSource extends DPushSource {
   @ConfigDefBean
   public DataLakeSourceConfig dataLakeConfig;
   @ConfigDefBean
   public SpoolDirConfigBean spoolDirConfig;

   protected PushSource createPushSource() {
      if (this.spoolDirConfig.dataFormat == DataFormat.AVRO) {
         this.spoolDirConfig.dataFormatConfig.avroSchemaSource = OriginAvroSchemaSource.SOURCE;
      }

      return new DataLakeSource(this.spoolDirConfig, this.dataLakeConfig);
   }
}
