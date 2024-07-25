package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;

@StageDef(
   version = 7,
   label = "Hadoop FS",
   description = "Writes to a Hadoop file system",
   icon = "hdfs.png",
   privateClassLoader = true,
   upgrader = HdfsTargetUpgrader.class,
   upgraderDef = "upgrader/HdfsDTarget.yaml",
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_m2m_skm_zq",
   tags = {"HDFS", "Hadoop", "File", "FileSystem", "FS"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"hdfsTargetConfigBean.dataGeneratorFormatConfig.includeSchema"})
@GenerateResourceBundle
public class HdfsDTarget extends DTarget {
   @ConfigDefBean
   public HdfsTargetConfigBean hdfsTargetConfigBean;

   protected Target createTarget() {
      return new HdfsTarget(this.hdfsTargetConfigBean);
   }
}
