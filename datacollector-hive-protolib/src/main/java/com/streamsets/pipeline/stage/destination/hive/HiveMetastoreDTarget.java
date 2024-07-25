package com.streamsets.pipeline.stage.destination.hive;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 4,
   label = "Hive Metastore",
   description = "Updates the Hive Metastore.",
   icon = "hive.png",
   privateClassLoader = true,
   upgrader = HiveMetastoreTargetUpgrader.class,
   upgraderDef = "upgrader/HiveMetastoreDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_a4n_1ft_zv",
   producesEvents = true
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class HiveMetastoreDTarget extends DTarget {
   @ConfigDefBean
   public HMSTargetConfigBean conf;

   protected Target createTarget() {
      return new HiveMetastoreTarget(this.conf);
   }
}
