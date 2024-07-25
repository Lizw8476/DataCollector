package com.streamsets.pipeline.stage.destination.mapr;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 1,
   label = "MapR DB JSON",
   description = "Writes to MapR DB JSON Document Database",
   icon = "mapr_db.png",
   privateClassLoader = true,
   upgrader = MapRJsonTargetUpgrader.class,
   upgraderDef = "upgrader/MapRJsonDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_wq3_wkj_dy"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class MapRJsonDTarget extends DTarget {
   @ConfigDefBean(
      groups = {"MAPR_JSON"}
   )
   public MapRJsonConfigBean mapRJsonConfigBean;

   protected Target createTarget() {
      return new MapRJsonTarget(this.mapRJsonConfigBean);
   }
}
