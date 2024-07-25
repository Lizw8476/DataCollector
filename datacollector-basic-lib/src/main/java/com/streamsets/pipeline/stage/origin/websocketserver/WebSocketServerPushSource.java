package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.websocket.Groups;
import com.streamsets.pipeline.lib.websocket.WebSocketOriginGroups;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;

public class WebSocketServerPushSource extends AbstractWebSocketServerPushSource {
   private final WebSocketConfigs webSocketConfigs;
   private final DataFormat dataFormat;
   private final DataParserFormatConfig dataFormatConfig;
   private final ResponseConfigBean responseConfig;

   public WebSocketServerPushSource(WebSocketConfigs webSocketConfigs, DataFormat dataFormat, DataParserFormatConfig dataFormatConfig, ResponseConfigBean responseConfig) {
      super(webSocketConfigs, new PushWebSocketReceiver(webSocketConfigs, dataFormatConfig, responseConfig));
      this.webSocketConfigs = webSocketConfigs;
      this.dataFormat = dataFormat;
      this.dataFormatConfig = dataFormatConfig;
      this.responseConfig = responseConfig;
   }

   protected List init() {
      List issues = this.webSocketConfigs.init(this.getContext());
      this.dataFormatConfig.stringBuilderPoolSize = this.webSocketConfigs.getMaxConcurrentRequests();
      this.dataFormatConfig.init(this.getContext(), this.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      this.responseConfig.dataGeneratorFormatConfig.init(this.getContext(), this.responseConfig.dataFormat, WebSocketOriginGroups.WEB_SOCKET_RESPONSE.name(), "responseConfig.dataGeneratorFormatConfig", issues);
      issues.addAll(this.getReceiver().init(this.getContext()));
      if (issues.isEmpty()) {
         issues.addAll(super.init());
      }

      return issues;
   }

   public void destroy() {
      super.destroy();
      this.getReceiver().destroy();
      this.webSocketConfigs.destroy();
   }
}
