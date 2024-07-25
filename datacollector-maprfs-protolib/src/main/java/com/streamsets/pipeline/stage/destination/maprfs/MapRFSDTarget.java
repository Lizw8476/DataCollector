package com.streamsets.pipeline.stage.destination.maprfs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.stage.destination.hdfs.HdfsDTarget;

@StageDef(
   version = 2,
   label = "MapR FS",
   description = "Writes to a MapR filesystem",
   icon = "mapr_xd.png",
   producesEvents = true,
   privateClassLoader = false,
   upgrader = MapRFSTargetUpgrader.class,
   upgraderDef = "upgrader/MapRFSDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_spl_1fj_fv"
)
@HideConfigs({"hdfsTargetConfigBean.dataGeneratorFormatConfig.includeSchema"})
@GenerateResourceBundle
public class MapRFSDTarget extends HdfsDTarget {
   protected Target createTarget() {
      if (this.hdfsTargetConfigBean.hdfsUri == null || this.hdfsTargetConfigBean.hdfsUri.isEmpty()) {
         this.hdfsTargetConfigBean.hdfsUri = "maprfs:///";
      }

      return super.createTarget();
   }
}
