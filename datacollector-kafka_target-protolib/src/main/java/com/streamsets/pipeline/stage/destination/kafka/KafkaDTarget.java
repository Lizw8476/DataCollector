package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;

@StageDef(
   version = 13,
   label = "Kafka Producer",
   description = "Writes data to Kafka",
   icon = "kafka.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   upgrader = KafkaTargetUpgrader.class,
   upgraderDef = "upgrader/KafkaDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_q4d_4yl_zq"
)
@ConfigGroups(KafkaDestinationGroups.class)
@GenerateResourceBundle
public class KafkaDTarget extends DTarget {
   @ConfigDefBean
   public KafkaTargetConfig conf;
   @ConfigDefBean(
      groups = {"RESPONSE"}
   )
   public ToOriginResponseConfig responseConf = new ToOriginResponseConfig();

   protected Target createTarget() {
      return new KafkaTarget(this.conf, this.responseConf);
   }
}
