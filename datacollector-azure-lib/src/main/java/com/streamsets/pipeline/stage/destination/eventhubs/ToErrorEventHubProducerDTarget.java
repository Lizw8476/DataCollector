package com.streamsets.pipeline.stage.destination.eventhubs;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;

@StageDef(
   version = 4,
   label = "Write to Azure Event Hub",
   description = "",
   icon = "",
   recordsByRef = true,
   upgraderDef = "upgrader/ToErrorEventHubProducerDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_in4_f5q_1bb"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"producerConf.dataFormat"}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorEventHubProducerDTarget extends EventHubProducerDTarget {
   protected Target createTarget() {
      this.producerConf.dataFormat = DataFormat.SDC_JSON;
      return new EventHubProducerTarget(this.commonConf, this.producerConf);
   }
}
