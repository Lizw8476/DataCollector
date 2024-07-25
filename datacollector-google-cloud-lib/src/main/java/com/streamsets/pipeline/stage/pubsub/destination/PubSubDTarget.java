package com.streamsets.pipeline.stage.pubsub.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.pubsub.lib.Groups;

@StageDef(
   version = 6,
   label = "Google Pub Sub Publisher",
   description = "Publishes messages to Google Pub/Sub",
   icon = "pubsub.png",
   upgrader = PubSubTargetUpgrader.class,
   upgraderDef = "upgrader/PubSubDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_n1k_sk1_v1b"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class PubSubDTarget extends DTarget {
   @ConfigDefBean
   public PubSubTargetConfig conf = new PubSubTargetConfig();

   protected Target createTarget() {
      this.conf.dataFormatConfig.isDelimited = this.conf.isDelimited;
      return new PubSubTarget(this.conf);
   }
}
