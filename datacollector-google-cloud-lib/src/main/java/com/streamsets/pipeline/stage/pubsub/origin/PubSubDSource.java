package com.streamsets.pipeline.stage.pubsub.origin;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.stage.pubsub.lib.Groups;

@StageDef(
   version = 6,
   label = "Google Pub Sub Subscriber",
   description = "Consumes messages from a Google Pub/Sub subscription",
   icon = "pubsub.png",
   recordsByRef = true,
   execution = {ExecutionMode.STANDALONE},
   upgraderDef = "upgrader/PubSubDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_jvp_f5l_r1b",
   tags = {"GCP", "Google", "Pub", "Sub", "Subscriber", "Cloud", "Platform", "JMS"}
)
@ConfigGroups(Groups.class)
public class PubSubDSource extends DPushSource {
   @ConfigDefBean
   public PubSubSourceConfig conf = new PubSubSourceConfig();

   protected PushSource createPushSource() {
      return new PubSubSource(this.conf);
   }
}
