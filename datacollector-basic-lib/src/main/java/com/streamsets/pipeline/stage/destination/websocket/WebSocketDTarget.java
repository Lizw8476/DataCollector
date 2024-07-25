package com.streamsets.pipeline.stage.destination.websocket;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.websocket.Groups;

@StageDef(
   version = 5,
   label = "WebSocket Client",
   description = "Uses a WebSocket client to write data",
   icon = "websockets.png",
   recordsByRef = true,
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   onlineHelpRefUrl = "index.html?contextID=task_erb_pjn_lz",
   upgrader = WebSocketTargetUpgrader.class,
   upgraderDef = "upgrader/WebSocketDTarget.yaml",
   tags = {"Web Socket", "Client"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.tlsConfig.useRemoteKeyStore", "conf.tlsConfig.keyStoreFilePath", "conf.tlsConfig.privateKey", "conf.tlsConfig.certificateChain", "conf.tlsConfig.keyStoreType", "conf.tlsConfig.keyStorePassword", "conf.tlsConfig.keyStoreAlgorithm"})
@GenerateResourceBundle
public class WebSocketDTarget extends DTarget {
   @ConfigDefBean
   public WebSocketTargetConfig conf;

   protected Target createTarget() {
      return new WebSocketTarget(this.conf);
   }
}
