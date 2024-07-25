package com.streamsets.pipeline.stage.pubsub.destination;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;

@StageDef(
   version = 6,
   label = "Write to Google Pub Sub",
   description = "Writes error records to Google Pub Sub",
   upgrader = PubSubTargetUpgrader.class,
   upgraderDef = "upgrader/ToErrorPubSubDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"conf.dataFormat"}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorPubSubDTarget extends PubSubDTarget {
   protected Target createTarget() {
      this.conf.dataFormat = DataFormat.SDC_JSON;
      return new PubSubTarget(this.conf);
   }
}
