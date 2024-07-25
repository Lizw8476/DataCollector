package com.streamsets.pipeline.stage.origin.eventhubs;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.eventhubs.EventHubConfigBean;
import com.streamsets.pipeline.lib.eventhubs.Groups;

@StageDef(
   version = 6,
   label = "Azure IoT/Event Hub Consumer",
   description = "Reads data from Azure Event Hub",
   icon = "event-hubs-multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgraderDef = "upgrader/EventHubConsumerDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_t14_c5q_1bb",
   tags = {"Azure", "Microsoft", "IOT", "Event", "Hub", "Consumer"}
)
@HideConfigs({"consumerConfigBean.dataFormatConfig.jsonContent"})
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class EventHubConsumerDSource extends DPushSource {
   @ConfigDefBean
   public EventHubConfigBean commonConf;
   @ConfigDefBean
   public EventHubConsumerConfigBean consumerConfigBean;

   protected PushSource createPushSource() {
      return new EventHubConsumerSource(this.commonConf, this.consumerConfigBean);
   }
}
