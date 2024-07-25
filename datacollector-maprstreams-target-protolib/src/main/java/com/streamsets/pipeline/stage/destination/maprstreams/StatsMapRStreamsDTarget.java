package com.streamsets.pipeline.stage.destination.maprstreams;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.kafka.KafkaTarget;
import com.streamsets.pipeline.stage.destination.kafka.KafkaTargetConfig;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;

@StageDef(
   version = 6,
   label = "Write to MapR Streams",
   description = "Writes Pipeline Statistic records to MapR Streams",
   icon = "mapr_es.png",
   upgrader = MapRStreamsTargetUpgrader.class,
   upgraderDef = "upgrader/StatsMapRStreamsDTarget.yaml",
   onlineHelpRefUrl = ""
)
@StatsAggregatorStage
@HideStage({Type.STATS_AGGREGATOR_STAGE})
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"maprStreamsTargetConfigBean.dataFormat", "maprStreamsTargetConfigBean.mapRStreamsTargetConfig.singleMessagePerBatch"}
)
@GenerateResourceBundle
public class StatsMapRStreamsDTarget extends MapRStreamsDTarget {
   protected Target createTarget() {
      KafkaTargetConfig kafkaTargetConfig = this.convertToKafkaConfigBean(this.maprStreamsTargetConfigBean);
      kafkaTargetConfig.dataFormat = DataFormat.SDC_JSON;
      return new KafkaTarget(kafkaTargetConfig, new ToOriginResponseConfig());
   }
}
