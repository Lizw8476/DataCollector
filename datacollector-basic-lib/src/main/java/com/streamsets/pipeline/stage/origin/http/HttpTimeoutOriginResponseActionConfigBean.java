package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeUnitEL;

public class HttpTimeoutOriginResponseActionConfigBean extends HttpResponseActionConfigBean {
   public static final ResponseAction DEFAULT_ACTION;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Action for timeout",
      description = "Action to take when the request times out (server does not respond within read timeout parameter)",
      group = "#0",
      defaultValue = "RETRY_IMMEDIATELY",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED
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
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeUnitEL.class},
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
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "action",
      triggeredByValue = {"RETRY_LINEAR_BACKOFF", "RETRY_EXPONENTIAL_BACKOFF", "RETRY_IMMEDIATELY"}
   )
   public int maxNumRetries;

   public HttpTimeoutOriginResponseActionConfigBean(int maxNumRetries, long backoffInterval, ResponseAction action) {
      this.action = DEFAULT_ACTION;
      this.backoffInterval = 1000L;
      this.maxNumRetries = 10;
      this.maxNumRetries = maxNumRetries;
      this.backoffInterval = backoffInterval;
      this.action = action;
   }

   public HttpTimeoutOriginResponseActionConfigBean(long backoffInterval, ResponseAction action) {
      this(-1, backoffInterval, action);
   }

   public HttpTimeoutOriginResponseActionConfigBean() {
      this.action = DEFAULT_ACTION;
      this.backoffInterval = 1000L;
      this.maxNumRetries = 10;
   }

   public int getStatusCode() {
      return -1;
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
      DEFAULT_ACTION = ResponseAction.RETRY_IMMEDIATELY;
   }
}
