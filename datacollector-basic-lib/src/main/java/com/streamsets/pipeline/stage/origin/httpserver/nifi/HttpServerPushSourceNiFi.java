package com.streamsets.pipeline.stage.origin.httpserver.nifi;

import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.http.AbstractHttpReceiverServer;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiverServer;
import com.streamsets.pipeline.stage.origin.httpserver.HttpServerPushSource;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

public class HttpServerPushSourceNiFi extends HttpServerPushSource {
   public HttpServerPushSourceNiFi(HttpConfigs httpConfigs, int maxRequestSizeMB, DataFormat dataFormat, DataParserFormatConfig dataFormatConfig) {
      super(httpConfigs, maxRequestSizeMB, dataFormat, dataFormatConfig);
   }

   protected AbstractHttpReceiverServer getHttpReceiver() {
      return new HttpReceiverServer(this.getHttpConfigs(), this.getReceiver(), this.getErrorQueue());
   }
}
