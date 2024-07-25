package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.http.HttpStatusOriginResponseActionConfigBean;
import com.streamsets.pipeline.stage.origin.http.ResponseAction;

public class HttpStatusProcessorResponseActionConfigBean extends HttpStatusOriginResponseActionConfigBean {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Pass Records",
      description = "Pass input records downstream instead of generating error records or upon failure of configured retries.",
      defaultValue = "false",
      group = "#0",
      displayPosition = 200,
      dependsOn = "action",
      triggeredByValue = {"ERROR_RECORD", "RETRY_LINEAR_BACKOFF", "RETRY_EXPONENTIAL_BACKOFF", "RETRY_IMMEDIATELY"}
   )
   public boolean passRecord = false;

   public HttpStatusProcessorResponseActionConfigBean(int statusCode, int maxNumRetries, long backoffInterval, ResponseAction action, boolean passRecord) {
      this.statusCode = statusCode;
      this.maxNumRetries = maxNumRetries;
      this.backoffInterval = backoffInterval;
      this.action = action;
      this.passRecord = passRecord;
   }

   public HttpStatusProcessorResponseActionConfigBean() {
   }

   public boolean isPassRecord() {
      return this.passRecord;
   }

   public boolean passRecordsAllowed() {
      return true;
   }
}
