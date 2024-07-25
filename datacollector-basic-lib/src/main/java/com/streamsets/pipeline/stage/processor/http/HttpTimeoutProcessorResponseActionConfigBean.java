package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.http.HttpTimeoutOriginResponseActionConfigBean;
import com.streamsets.pipeline.stage.origin.http.ResponseAction;

public class HttpTimeoutProcessorResponseActionConfigBean extends HttpTimeoutOriginResponseActionConfigBean {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Pass Record",
      description = "Pass record along the pipeline unchanged when all retries fail.",
      defaultValue = "false",
      group = "#0",
      displayPosition = 200,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "action",
      triggeredByValue = {"ERROR_RECORD", "RETRY_LINEAR_BACKOFF", "RETRY_EXPONENTIAL_BACKOFF", "RETRY_IMMEDIATELY"}
   )
   public boolean passRecord;

   public HttpTimeoutProcessorResponseActionConfigBean(int maxNumRetries, long backoffInterval, ResponseAction action, boolean passRecord) {
      this.passRecord = false;
      this.maxNumRetries = maxNumRetries;
      this.backoffInterval = backoffInterval;
      this.action = action;
      this.passRecord = passRecord;
   }

   public HttpTimeoutProcessorResponseActionConfigBean(long backoffInterval, ResponseAction action) {
      this(-1, backoffInterval, action, false);
   }

   public HttpTimeoutProcessorResponseActionConfigBean() {
      this.passRecord = false;
   }

   public boolean isPassRecord() {
      return this.passRecord;
   }

   public boolean passRecordsAllowed() {
      return true;
   }
}
