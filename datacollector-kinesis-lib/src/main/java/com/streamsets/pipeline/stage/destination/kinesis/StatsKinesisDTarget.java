package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;

@StageDef(
   version = 10,
   label = "Write to Kinesis",
   description = "Writes Pipeline Statistic records to Kinesis",
   icon = "",
   upgrader = KinesisTargetUpgrader.class,
   upgraderDef = "upgrader/StatsKinesisDTarget.yaml",
   onlineHelpRefUrl = ""
)
@ConfigGroups(Groups.class)
@StatsAggregatorStage
@HideStage({Type.STATS_AGGREGATOR_STAGE})
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"kinesisConfig.dataFormat", "kinesisConfig.preserveOrdering", "kinesisConfig.connection.proxyConfig.connectionTimeout", "kinesisConfig.connection.proxyConfig.socketTimeout", "kinesisConfig.connection.proxyConfig.retryCount", "kinesisConfig.connection.proxyConfig.useProxy"}
)
@GenerateResourceBundle
public class StatsKinesisDTarget extends DTarget {
   @ConfigDefBean(
      groups = {"KINESIS", "DATA_FORMAT"}
   )
   public KinesisProducerConfigBean kinesisConfig;

   protected Target createTarget() {
      this.kinesisConfig.dataFormat = DataFormat.SDC_JSON;
      this.kinesisConfig.preserveOrdering = true;
      return new KinesisTarget(this.kinesisConfig, new ToOriginResponseConfig());
   }
}
