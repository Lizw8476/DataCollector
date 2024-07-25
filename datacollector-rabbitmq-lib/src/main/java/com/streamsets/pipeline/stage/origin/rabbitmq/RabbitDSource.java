package com.streamsets.pipeline.stage.origin.rabbitmq;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;
import com.streamsets.pipeline.lib.rabbitmq.config.Groups;

@StageDef(
   version = 9,
   label = "RabbitMQ Consumer",
   description = "Reads data from a RabbitMQ source.",
   icon = "rabbitmq.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgrader = RabbitSourceUpgrader.class,
   upgraderDef = "upgrader/RabbitDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_hrz_mq1_h5",
   tags = {"Rabbit", "RabbitMQ", "MQ"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.dataFormatConfig.compression", "conf.dataFormatConfig.compressionLibrary"})
@GenerateResourceBundle
public class RabbitDSource extends DSourceOffsetCommitter {
   @ConfigDefBean(
      groups = {"RABBITMQ", "QUEUE", "EXCHANGE", "TLS", "ADVANCED", "DATA_FORMAT"}
   )
   public RabbitSourceConfigBean conf;

   protected Source createSource() {
      return new RabbitSource(this.conf);
   }
}
