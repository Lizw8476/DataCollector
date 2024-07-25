package com.streamsets.pipeline.stage.destination.maprdb;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.stage.destination.hbase.HBaseDTarget;

@StageDef(
   version = 1,
   label = "MapR DB",
   description = "Writes to a MapR DB",
   icon = "mapr_db.png",
   upgraderDef = "upgrader/MapRDBDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pgk_p2z_yv"
)
@HideConfigs({"hBaseConnectionConfig.zookeeperQuorum", "hBaseConnectionConfig.clientPort", "hBaseConnectionConfig.zookeeperParentZNode"})
@GenerateResourceBundle
public class MapRDBDTarget extends HBaseDTarget {
   protected Target createTarget() {
      return new MapRDBTarget(this.hBaseConnectionConfig, this.hbaseRowKey, this.rowKeyStorageType, this.hbaseFieldColumnMapping, this.implicitFieldMapping, this.ignoreMissingFieldPath, this.ignoreInvalidColumn, this.validateTableExistence, this.timeDriver);
   }
}
