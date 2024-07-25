package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;

@StageDef(
   version = 13,
   label = "Write to Kafka",
   description = "Writes records to Kafka as SDC Records",
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r",
   upgrader = KafkaTargetUpgrader.class,
   upgraderDef = "upgrader/KafkaDTarget.yaml"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"conf.dataFormat", "conf.keySerializer", "conf.valueSerializer", "responseConf.sendResponseToOrigin"}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorKafkaDTarget extends KafkaDTarget {
   protected Target createTarget() {
      this.conf.dataFormat = DataFormat.SDC_JSON;
      this.conf.keySerializer = Serializer.STRING;
      this.conf.valueSerializer = Serializer.DEFAULT;
      return new KafkaTarget(this.conf, new ToOriginResponseConfig());
   }
}
