package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;

@StageDef(
   version = 6,
   label = "Write to Kafka",
   description = "Writes Pipeline Statistic records to Kafka",
   onlineHelpRefUrl = "",
   upgrader = KafkaTargetUpgrader.class,
   upgraderDef = "upgrader/StatsKafkaDTarget.yaml"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"conf.dataFormat", "conf.singleMessagePerBatch", "responseConf.sendResponseToOrigin"}
)
@StatsAggregatorStage
@HideStage({Type.STATS_AGGREGATOR_STAGE})
@GenerateResourceBundle
public class StatsKafkaDTarget extends KafkaDTarget {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.STRING,
      defaultValue = "localhost:2181",
      label = "ZooKeeper URI",
      description = "Comma-separated list of ZooKeepers followed by optional chroot path. Use format: <HOST1>:<PORT1>,<HOST2>:<PORT2>,<HOST3>:<PORT3>/<ital><CHROOT_PATH></ital>",
      displayPosition = 100,
      group = "KAFKA"
   )
   public String zookeeperConnect;

   protected Target createTarget() {
      this.conf.dataFormat = DataFormat.SDC_JSON;
      return new KafkaTarget(this.conf, new ToOriginResponseConfig());
   }
}
