package com.streamsets.pipeline.stage.destination.devnull;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.HideStage.Type;

@StageDef(
   version = 1,
   label = "Discard",
   description = "Discards records and events",
   icon = "",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/ToErrorNullDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
@ErrorStage
@PipelineLifecycleStage
@HideStage({Type.ERROR_STAGE, Type.LIFECYCLE_STAGE})
@GenerateResourceBundle
public class ToErrorNullDTarget extends NullDTarget {
}
