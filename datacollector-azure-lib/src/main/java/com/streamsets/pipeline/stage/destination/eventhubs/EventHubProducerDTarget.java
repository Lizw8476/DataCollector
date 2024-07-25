package com.streamsets.pipeline.stage.destination.eventhubs;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.eventhubs.EventHubConfigBean;
import com.streamsets.pipeline.lib.eventhubs.Groups;

@StageDef(
   version = 4,
   label = "Azure Event Hub Producer",
   description = "Writes data to Azure Event Hub",
   icon = "event-hubs.png",
   recordsByRef = true,
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   upgraderDef = "upgrader/EventHubProducerDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_in4_f5q_1bb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class EventHubProducerDTarget extends DTarget {
   @ConfigDefBean
   public EventHubConfigBean commonConf;
   @ConfigDefBean
   public EventHubProducerConfigBean producerConf;

   protected Target createTarget() {
      return new EventHubProducerTarget(this.commonConf, this.producerConf);
   }
}
