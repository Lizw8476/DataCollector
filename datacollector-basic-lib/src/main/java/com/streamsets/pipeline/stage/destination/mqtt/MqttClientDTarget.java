package com.streamsets.pipeline.stage.destination.mqtt;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.mqtt.Groups;
import com.streamsets.pipeline.lib.mqtt.MqttClientConfigBean;

@StageDef(
   version = 8,
   label = "MQTT Publisher",
   description = "Uses an MQTT Client to publish data to a topic on the MQTT Broker",
   icon = "mqtt.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_vbn_cyt_lz",
   upgrader = MqttClientTargetUpgrader.class,
   upgraderDef = "upgrader/MqttClientDTarget.yaml"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class MqttClientDTarget extends DTarget {
   @ConfigDefBean
   public MqttClientConfigBean commonConf;
   @ConfigDefBean
   public MqttClientTargetConfigBean publisherConf;

   protected Target createTarget() {
      return new MqttClientTarget(this.commonConf, this.publisherConf);
   }
}
