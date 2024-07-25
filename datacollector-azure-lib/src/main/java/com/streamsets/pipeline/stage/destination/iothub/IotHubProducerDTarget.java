package com.streamsets.pipeline.stage.destination.iothub;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 3,
   label = "Azure IoT Hub Producer",
   description = "Writes data to Azure IoT Hub",
   icon = "azure-iot-hub.png",
   recordsByRef = true,
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   upgraderDef = "upgrader/IotHubProducerDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_tqc_vkq_1bb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class IotHubProducerDTarget extends DTarget {
   @ConfigDefBean
   public IotHubProducerConfigBean producerConf;

   protected Target createTarget() {
      return new IotHubProducerTarget(this.producerConf);
   }
}
