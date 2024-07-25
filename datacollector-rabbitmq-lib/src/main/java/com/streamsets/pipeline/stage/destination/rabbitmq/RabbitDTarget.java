package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.rabbitmq.config.Groups;

@StageDef(
   version = 8,
   label = "RabbitMQ Producer",
   description = "Writes data to RabbitMQ",
   icon = "rabbitmq.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgrader = RabbitTargetUpgrader.class,
   upgraderDef = "upgrader/RabbitDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_rwy_wn5_2v"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class RabbitDTarget extends DTarget {
   @ConfigDefBean(
      groups = {"RABBITMQ", "QUEUE", "EXCHANGE", "TLS", "ADVANCED", "DATA_FORMAT"}
   )
   public RabbitTargetConfigBean conf;

   protected Target createTarget() {
      return new RabbitTarget(this.conf);
   }
}
