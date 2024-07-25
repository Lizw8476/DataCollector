package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.websocket.WebSocketOriginGroups;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

@StageDef(
   version = 19,
   label = "WebSocket Server",
   description = "Listens for requests on a WebSocket endpoint",
   icon = "websockets_multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_mzv_cvc_3z",
   sendsResponse = true,
   upgrader = WebSocketServerPushSourceUpgrader.class,
   upgraderDef = "upgrader/WebSocketServerDPushSource.yaml",
   tags = {"Web Socket", "Server"}
)
@ConfigGroups(WebSocketOriginGroups.class)
@HideConfigs({"dataFormatConfig.verifyChecksum", "dataFormatConfig.avroSchemaSource", "webSocketConfigs.tlsConfigBean.useRemoteTrustStore", "webSocketConfigs.tlsConfigBean.trustStoreFilePath", "webSocketConfigs.tlsConfigBean.trustedCertificates", "webSocketConfigs.tlsConfigBean.trustStoreType", "webSocketConfigs.tlsConfigBean.trustStorePassword", "webSocketConfigs.tlsConfigBean.trustStoreAlgorithm"})
@GenerateResourceBundle
public class WebSocketServerDPushSource extends DPushSource {
   @ConfigDefBean
   public WebSocketConfigs webSocketConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "HTTP payload data format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDefBean(
      groups = {"WEB_SOCKET_RESPONSE"}
   )
   public ResponseConfigBean responseConfig = new ResponseConfigBean();

   protected PushSource createPushSource() {
      return new WebSocketServerPushSource(this.webSocketConfigs, this.dataFormat, this.dataFormatConfig, this.responseConfig);
   }
}
