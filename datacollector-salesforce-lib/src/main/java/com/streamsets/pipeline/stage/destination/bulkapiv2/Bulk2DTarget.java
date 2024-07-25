package com.streamsets.pipeline.stage.destination.bulkapiv2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.salesforce.Bulk2TargetConfigBean;

@StageDef(
   version = 2,
   label = "Salesforce Bulk API 2.0",
   description = "Writes data to Salesforce via Bulk API 2.0",
   icon = "salesforce.png",
   recordsByRef = true,
   upgraderDef = "upgrader/Bulk2DTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_dwh_qm2_xsb"
)
@ConfigGroups(Bulk2TargetGroups.class)
@GenerateResourceBundle
@HideConfigs({"forceConfig.connection.subscribeTimeout", "forceConfig.connection.handshakeTimeout", "forceConfig.useCompression", "forceConfig.showTrace"})
public class Bulk2DTarget extends DTarget {
   @ConfigDefBean
   public Bulk2TargetConfigBean forceConfig;

   protected Target createTarget() {
      return new Bulk2Target(this.forceConfig);
   }
}
