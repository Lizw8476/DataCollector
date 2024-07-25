package com.streamsets.pipeline.stage.destination.coap;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.coap.Groups;

@StageDef(
   version = 4,
   label = "CoAP Client",
   description = "Uses a CoAP client to write data",
   icon = "coap.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   recordsByRef = true,
   upgraderDef = "upgrader/CoapClientDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_d2p_w3n_sz"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class CoapClientDTarget extends DTarget {
   @ConfigDefBean
   public CoapClientTargetConfig conf;

   protected Target createTarget() {
      return new CoapClientTarget(this.conf);
   }
}
