package com.streamsets.pipeline.stage.kinetica;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

/** @deprecated */
@StageDef(
   version = 1,
   label = "KineticaDB",
   description = "Inserts data into KineticaDB",
   icon = "kinetica.png",
   beta = true,
   upgraderDef = "upgrader/KineticaDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_r1q_vxg_qbb"
)
@Deprecated
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class KineticaDTarget extends DTarget {
   @ConfigDefBean
   public KineticaConfigBean conf;

   protected Target createTarget() {
      return new KineticaTarget(this.conf);
   }
}
