package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.origin.httpserver.Groups;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.ArrayList;
import java.util.List;

public class CoapServerPushSource extends AbstractCoapServerPushSource<CoapReceiver> {
   private final CoapServerConfigs coAPServerConfigs;
   private final DataFormat dataFormat;
   private final DataParserFormatConfig dataFormatConfig;

   CoapServerPushSource(CoapServerConfigs coAPServerConfigs, DataFormat dataFormat, DataParserFormatConfig dataFormatConfig) {
      super(coAPServerConfigs, new PushCoapReceiver(coAPServerConfigs, dataFormatConfig));
      this.coAPServerConfigs = coAPServerConfigs;
      this.dataFormat = dataFormat;
      this.dataFormatConfig = dataFormatConfig;
   }

   protected List init() {
      List issues = new ArrayList();
      this.dataFormatConfig.stringBuilderPoolSize = this.coAPServerConfigs.maxConcurrentRequests;
      this.dataFormatConfig.init(this.getContext(), this.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      issues.addAll(this.getReceiver().init(this.getContext()));
      if (issues.isEmpty()) {
         issues.addAll(super.init());
      }

      return issues;
   }
}
