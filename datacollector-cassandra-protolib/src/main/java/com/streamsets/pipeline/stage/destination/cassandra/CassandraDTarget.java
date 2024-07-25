package com.streamsets.pipeline.stage.destination.cassandra;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@GenerateResourceBundle
@StageDef(
   version = 8,
   label = "Cassandra",
   description = "Writes data to Cassandra",
   icon = "cassandra.png",
   upgrader = CassandraTargetUpgrader.class,
   upgraderDef = "upgrader/CassandraDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_t1d_z3l_sr"
)
@ConfigGroups(Groups.class)
public class CassandraDTarget extends DTarget {
   @ConfigDefBean
   public CassandraTargetConfig conf = new CassandraTargetConfig();

   protected Target createTarget() {
      return new CassandraTarget(this.conf);
   }
}
