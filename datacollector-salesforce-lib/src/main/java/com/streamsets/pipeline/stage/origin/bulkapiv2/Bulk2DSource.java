package com.streamsets.pipeline.stage.origin.bulkapiv2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;

@StageDef(
   version = 2,
   label = "Salesforce Bulk API 2.0",
   description = "Reads data from Salesforce via Bulk API 2.0",
   icon = "salesforce.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class},
   upgraderDef = "upgrader/Bulk2DSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_xv1_vl2_xsb",
   tags = {"Salesforce", "2.0", "BULK"}
)
@ConfigGroups(Bulk2SourceGroups.class)
@GenerateResourceBundle
@HideConfigs({"forceConfig.connection.subscribeTimeout", "forceConfig.connection.handshakeTimeout", "forceConfig.useCompression", "forceConfig.showTrace"})
public class Bulk2DSource extends DPushSource {
   @ConfigDefBean
   public Bulk2SourceConfigBean forceConfig;

   protected PushSource createPushSource() {
      return new Bulk2Source(this.forceConfig);
   }
}
