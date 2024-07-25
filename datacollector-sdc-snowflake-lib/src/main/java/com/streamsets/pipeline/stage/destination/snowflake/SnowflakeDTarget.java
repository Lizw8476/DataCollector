package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 24,
   label = "Snowflake",
   description = "Fast data upload to Snowflake with Data Drift and CDC support",
   icon = "snowflake.png",
   upgrader = SnowflakeTargetUpgrader.class,
   upgraderDef = "upgrader/SnowflakeDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_nfs_c2k_mfb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"config.gcsStage.bucket", "config.blobStorageStage.connection.storageContainer", "config.s3Stage.bucket", "config.s3Stage.connection.useRegion", "config.s3Stage.connection.region", "config.s3Stage.connection.endpoint", "config.s3Stage.connection.isCustomEndpoint", "config.s3Stage.connection.signingRegion", "config.s3Stage.connection.specifiedCustomRegion", "config.data.parquetFileFormatConfig.parquetFormatConfig.formatVersion", "config.s3Stage.connection.awsConfig.isAssumeRole", "config.s3Stage.connection.awsConfig.roleARN", "config.s3Stage.connection.awsConfig.roleSessionName", "config.data.csvFileFormatConfig.trimSpaces"})
public class SnowflakeDTarget extends DTarget {
   @ConfigDefBean
   public SnowflakeTargetConfigBean config;

   protected Target createTarget() {
      return new SnowflakeTarget(this.config);
   }
}
