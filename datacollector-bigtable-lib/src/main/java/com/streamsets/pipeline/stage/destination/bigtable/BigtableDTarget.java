package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Google Bigtable",
   description = "Writes data to Google Cloud Bigtable",
   icon = "bigtable.png",
   upgraderDef = "upgrader/BigtableDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_op4_zmq_tx"
)
@ConfigGroups(Groups.class)
public class BigtableDTarget extends DTarget {
   @ConfigDefBean
   public BigtableConfigBean bigtableConfigBean;

   protected Target createTarget() {
      return new BigtableTarget(this.bigtableConfigBean);
   }
}
