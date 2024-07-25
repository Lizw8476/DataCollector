package com.streamsets.pipeline.stage.destination.localfilesystem;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.stage.destination.hdfs.HdfsTarget;

@StageDef(
   version = 6,
   label = "Local FS",
   description = "Writes to the local file system",
   icon = "localfilesystem.png",
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class},
   upgrader = LocalFileSystemTargetUpgrader.class,
   upgraderDef = "upgrader/LocalFileSystemDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_e33_3v5_1r"
)
@ConfigGroups(Groups.class)
@HideConfigs({"configs.hdfsUri", "configs.hdfsUser", "configs.hdfsKerberos", "configs.hdfsConfDir", "configs.hdfsConfigs", "configs.seqFileCompressionType", "configs.dataGeneratorFormatConfig.includeSchema"})
@GenerateResourceBundle
public class LocalFileSystemDTarget extends DTarget {
   @ConfigDefBean
   public LocalFileSystemConfigBean configs;

   protected Target createTarget() {
      return new HdfsTarget(this.configs);
   }
}
