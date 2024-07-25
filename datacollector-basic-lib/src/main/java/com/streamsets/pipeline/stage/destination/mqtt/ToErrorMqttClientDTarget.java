package com.streamsets.pipeline.stage.destination.mqtt;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;

@StageDef(
   version = 8,
   label = "Write to MQTT",
   description = "Writes error records to MQTT broker",
   icon = "mqtt.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r",
   upgrader = MqttClientTargetUpgrader.class,
   upgraderDef = "upgrader/ToErrorMqttClientDTarget.yaml"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"commonConf.connection.tlsConfig.useRemoteKeyStore", "commonConf.connection.tlsConfig.keyStoreFilePath", "commonConf.connection.tlsConfig.privateKey", "commonConf.connection.tlsConfig.certificateChain", "commonConf.connection.tlsConfig.keyStoreType", "commonConf.connection.tlsConfig.keyStorePassword", "commonConf.connection.tlsConfig.keyStoreAlgorithm", "publisherConf.dataFormat"}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorMqttClientDTarget extends MqttClientDTarget {
   protected Target createTarget() {
      this.publisherConf.dataFormat = DataFormat.SDC_JSON;
      return new MqttClientTarget(this.commonConf, this.publisherConf);
   }
}
