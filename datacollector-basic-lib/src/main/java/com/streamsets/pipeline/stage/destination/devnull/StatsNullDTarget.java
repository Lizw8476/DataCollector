package com.streamsets.pipeline.stage.destination.devnull;

import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.HideStage.Type;

@StageDef(
   version = 1,
   label = "Discard",
   description = "Discards Pipeline Statistic Records",
   icon = "",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/StatsNullDTarget.yaml",
   onlineHelpRefUrl = ""
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
@StatsAggregatorStage
@HideStage({Type.STATS_AGGREGATOR_STAGE})
@GenerateResourceBundle
public class StatsNullDTarget extends NullDTarget {
}
