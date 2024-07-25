package com.streamsets.pipeline.stage.origin.salesforce;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.salesforce.ForceSourceConfigBean;

@StageDef(
   version = 7,
   label = "Salesforce",
   description = "Reads data from Salesforce",
   icon = "salesforce.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class},
   upgrader = ForceSourceUpgrader.class,
   upgraderDef = "upgrader/ForceDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_h1n_bs3_rx",
   tags = {"Salesforce", "CRM"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"forceConfig.useCompression", "forceConfig.showTrace"})
public class ForceDSource extends DSource {
   @ConfigDefBean
   public ForceSourceConfigBean forceConfig;

   protected Source createSource() {
      return new ForceSource(this.forceConfig);
   }
}
