package com.streamsets.pipeline.stage.destination.devnull;

import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 1,
   label = "Trash",
   icon = "trash.png",
   description = "Discards records",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/NullDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ad4_qyl_zq"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
@GenerateResourceBundle
public class NullDTarget extends DTarget {
   protected Target createTarget() {
      return new NullTarget();
   }
}
