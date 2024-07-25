package com.streamsets.pipeline.stage.origin.httpserver;

import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.http.AbstractHttpReceiverServer;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.httpsource.AbstractHttpServerPushSource;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;

public class HttpServerPushSource extends AbstractHttpServerPushSource {
   private final HttpConfigs httpConfigs;
   private final DataFormat dataFormat;
   private final DataParserFormatConfig dataFormatConfig;

   public HttpServerPushSource(HttpConfigs httpConfigs, int maxRequestSizeMB, DataFormat dataFormat, DataParserFormatConfig dataFormatConfig) {
      super(httpConfigs, new PushHttpReceiver(httpConfigs, maxRequestSizeMB, dataFormatConfig));
      this.httpConfigs = httpConfigs;
      this.dataFormat = dataFormat;
      this.dataFormatConfig = dataFormatConfig;
   }

   protected List init() {
      List issues = this.getHttpConfigs().init(this.getContext());
      this.dataFormatConfig.stringBuilderPoolSize = this.httpConfigs.getMaxConcurrentRequests();
      this.dataFormatConfig.init(this.getContext(), this.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      issues.addAll(this.getReceiver().init(this.getContext()));
      if (issues.isEmpty()) {
         issues.addAll(super.init());
      }

      return issues;
   }

   public void destroy() {
      super.destroy();
      this.getReceiver().destroy();
      this.httpConfigs.destroy();
   }

   protected AbstractHttpReceiverServer getHttpReceiver() {
      return new HttpReceiverServerPush(this.httpConfigs, this.getReceiver(), this.getErrorQueue());
   }
}
