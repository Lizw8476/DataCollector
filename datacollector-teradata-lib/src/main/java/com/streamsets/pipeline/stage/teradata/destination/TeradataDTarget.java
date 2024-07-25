package com.streamsets.pipeline.stage.teradata.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 2,
   label = "Teradata (Preview)",
   description = "Writes data to Teradata tables",
   upgraderDef = "upgrader/TeradataDTarget.yaml",
   icon = "teradata.png",
   onlineHelpRefUrl = "index.html?contextID=task_tkl_4jf_b1c"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@HideConfigs({"config.dataLakeGen2Stage.connection.secureConnection", "config.s3Stage.connection.awsConfig.isAssumeRole", "config.s3Stage.connection.awsConfig.roleARN", "config.s3Stage.connection.awsConfig.roleSessionName", "config.data.stringSerializableFileFormatConfig.nullValue", "config.data.parquetFileFormatConfig.parquetFormatConfig.formatVersion"})
public class TeradataDTarget extends DTarget {
   @ConfigDefBean
   public TeradataConfigBean config;

   protected Target createTarget() {
      this.loadTeraDriver();
      return new TeradataTarget(this.config);
   }

   private void loadTeraDriver() {
      try {
         Class.forName("com.streamsets.pipeline.stage.teradata.lib.TeraDriverWrapper");
      } catch (NoClassDefFoundError | ClassNotFoundException var2) {
         throw new StageException(Errors.TERADATA_100, new Object[]{var2});
      }
   }
}
