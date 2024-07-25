package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@GenerateResourceBundle
@StageDef(
   version = 6,
   label = "Kudu",
   description = "Writes data to Kudu",
   icon = "kudu.png",
   privateClassLoader = true,
   onlineHelpRefUrl = "index.html?contextID=task_c4x_tmh_4v",
   upgrader = KuduTargetUpgrader.class,
   upgraderDef = "upgrader/KuduDTarget.yaml"
)
@ConfigGroups(Groups.class)
public class KuduDTarget extends DTarget {
   @ConfigDefBean
   public KuduConfigBean kuduConfigBean;

   protected Target createTarget() {
      return new KuduTarget(this.kuduConfigBean);
   }
}
