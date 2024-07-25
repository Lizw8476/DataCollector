package com.streamsets.pipeline.stage.destination.salesforce;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.salesforce.ForceTargetConfigBean;

@StageDef(
   version = 6,
   label = "Salesforce",
   description = "Writes data to Salesforce",
   icon = "salesforce.png",
   recordsByRef = true,
   upgraderDef = "upgrader/ForceDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ncv_153_rx"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"forceConfig.useCompression", "forceConfig.showTrace"})
public class ForceDTarget extends DTarget {
   @ConfigDefBean
   public ForceTargetConfigBean forceConfig;

   protected Target createTarget() {
      return new ForceTarget(this.forceConfig, true, false);
   }
}
