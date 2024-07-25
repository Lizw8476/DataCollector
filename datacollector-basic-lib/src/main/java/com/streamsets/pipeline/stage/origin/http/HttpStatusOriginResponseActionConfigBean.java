package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class HttpStatusOriginResponseActionConfigBean extends HttpResponseActionConfigBean {
   public static final ResponseAction DEFAULT_ACTION;
   public static final int DEFAULT_STATUS_CODE = 500;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "HTTP Status Code",
      description = "Status code for which the other settings apply.  Only non-2xx (i.e. not OK) codes are permitted.",
      defaultValue = "500",
      group = "#0",
      displayPosition = 1
   )
   public int statusCode = 500;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Action for status",
      description = "Action to take when the configured status code is received from the HTTP server",
      group = "#0",
      defaultValue = "RETRY_EXPONENTIAL_BACKOFF",
      displayPosition = 50
   )
   @ValueChooserModel(ResponseActionChooserValues.class)
   public ResponseAction action;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Base Backoff Interval (ms)",
      description = "Base backoff interval in milliseconds.  Defaults to 1000 (1 second).",
      defaultValue = "1000",
      group = "#0",
      displayPosition = 100,
      dependsOn = "action",
      triggeredByValue = {"RETRY_LINEAR_BACKOFF", "RETRY_EXPONENTIAL_BACKOFF"}
   )
   public long backoffInterval;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Retries",
      description = "The maximum number of times to retry the request before failing the stage.  A negative value will be treated as unlimited (i.e. infinite retries).",
      defaultValue = "10",
      group = "#0",
      displayPosition = 150,
      dependsOn = "action",
      triggeredByValue = {"RETRY_LINEAR_BACKOFF", "RETRY_EXPONENTIAL_BACKOFF", "RETRY_IMMEDIATELY"}
   )
   public int maxNumRetries;

   public HttpStatusOriginResponseActionConfigBean(int statusCode, int maxNumRetries, long backoffInterval, ResponseAction action) {
      this.action = ResponseAction.RETRY_EXPONENTIAL_BACKOFF;
      this.backoffInterval = 1000L;
      this.maxNumRetries = 10;
      this.statusCode = statusCode;
      this.maxNumRetries = maxNumRetries;
      this.backoffInterval = backoffInterval;
      this.action = action;
   }

   public HttpStatusOriginResponseActionConfigBean() {
      this.action = ResponseAction.RETRY_EXPONENTIAL_BACKOFF;
      this.backoffInterval = 1000L;
      this.maxNumRetries = 10;
   }

   public int getStatusCode() {
      return this.statusCode;
   }

   public long getBackoffInterval() {
      return this.backoffInterval;
   }

   public int getMaxNumRetries() {
      return this.maxNumRetries;
   }

   public ResponseAction getAction() {
      return this.action;
   }

   public boolean isPassRecord() {
      return false;
   }

   public boolean passRecordsAllowed() {
      return false;
   }

   static {
      DEFAULT_ACTION = ResponseAction.RETRY_EXPONENTIAL_BACKOFF;
   }
}
