package com.streamsets.pipeline.stage.origin.mqtt;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.mqtt.Groups;
import com.streamsets.pipeline.lib.mqtt.MqttClientConfigBean;

@StageDef(
   version = 9,
   label = "MQTT Subscriber",
   description = "Uses an MQTT client to subscribe to a topic on the MQTT Broker",
   icon = "mqtt_multithreaded.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_wnz_mxt_lz",
   upgrader = MqttClientSourceUpgrader.class,
   upgraderDef = "upgrader/MqttClientDSource.yaml",
   tags = {"MQTT", "MQ", "Subscriber", "Telemetry", "IOT"}
)
@HideConfigs({"subscriberConf.dataFormatConfig.jsonContent"})
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class MqttClientDSource extends DPushSource {
   @ConfigDefBean
   public MqttClientConfigBean commonConf;
   @ConfigDefBean
   public MqttClientSourceConfigBean subscriberConf;

   protected PushSource createPushSource() {
      return new MqttClientSource(this.commonConf, this.subscriberConf);
   }
}
