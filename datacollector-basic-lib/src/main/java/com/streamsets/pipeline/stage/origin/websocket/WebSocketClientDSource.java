package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.websocket.WebSocketOriginGroups;

@StageDef(
   version = 12,
   label = "WebSocket Client",
   description = "Uses a WebSocket client to read from a resource URL",
   icon = "websockets.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_u4n_rzk_fbb",
   sendsResponse = true,
   upgrader = WebSocketClientSourceUpgrader.class,
   upgraderDef = "upgrader/WebSocketClientDSource.yaml"
)
@HideConfigs({"conf.dataFormatConfig.jsonContent", "conf.tlsConfig.useRemoteKeyStore", "conf.tlsConfig.keyStoreFilePath", "conf.tlsConfig.privateKey", "conf.tlsConfig.certificateChain", "conf.tlsConfig.keyStoreType", "conf.tlsConfig.keyStorePassword", "conf.tlsConfig.keyStoreAlgorithm"})
@ConfigGroups(WebSocketOriginGroups.class)
@GenerateResourceBundle
public class WebSocketClientDSource extends DPushSource {
   @ConfigDefBean
   public WebSocketClientSourceConfigBean conf;
   @ConfigDefBean(
      groups = {"WEB_SOCKET_RESPONSE"}
   )
   public ResponseConfigBean responseConfig = new ResponseConfigBean();

   protected PushSource createPushSource() {
      return new WebSocketClientSource(this.conf, this.responseConfig);
   }
}
