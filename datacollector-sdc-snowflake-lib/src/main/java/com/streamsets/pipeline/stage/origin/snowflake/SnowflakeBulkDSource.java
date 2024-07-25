package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@StageDef(
   version = 7,
   label = "Snowflake Bulk",
   description = "Reads data from Snowflake source.",
   icon = "snowflake.png",
   upgraderDef = "upgrader/SnowflakeBulkDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_afr_qzr_3xb",
   tags = {"Snowflake", "BULK", "BULKLOAD"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"/config\\.data\\.csvFileFormatConfig.*", "/config\\.data\\.snowflakeFileFormatConfig.*", "/config\\.data\\.stringSerializableFileFormatConfig.*", "config.data.defaultsFromSnowflake", "config.data.fileFormatName", "config.data.fileFormat", "config.gcsStage.bucket", "config.blobStorageStage.connection.storageContainer", "config.s3Stage.bucket", "config.s3Stage.connection.useRegion", "config.s3Stage.connection.region", "config.s3Stage.connection.endpoint", "config.s3Stage.connection.isCustomEndpoint", "config.s3Stage.connection.signingRegion", "config.s3Stage.connection.specifiedCustomRegion", "config.s3Stage.connection.awsConfig.isAssumeRole", "config.s3Stage.connection.awsConfig.roleARN", "config.s3Stage.connection.awsConfig.roleSessionName"})
public class SnowflakeBulkDSource extends DPushSource {
   @ConfigDefBean
   public SnowflakeBulkSourceConfigBean config;

   protected PushSource createPushSource() {
      return new SnowflakeBulkSource(this.config);
   }
}
