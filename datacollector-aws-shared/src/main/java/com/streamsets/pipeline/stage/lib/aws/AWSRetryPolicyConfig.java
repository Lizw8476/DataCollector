package com.streamsets.pipeline.stage.lib.aws;

import com.amazonaws.retry.PredefinedBackoffStrategies;
import com.amazonaws.retry.PredefinedRetryPolicies;
import com.amazonaws.retry.RetryPolicy;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class AWSRetryPolicyConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "6",
      label = "Max Retries",
      description = "Maximum number of retry attempts for failed requests",
      displayPosition = 10020,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   public int maxErrorRetry = 6;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "100",
      label = "Retry Base Delay",
      description = "Base delay for the retry, in milliseconds. This value is doubled for each successive retry, up to the maximum backoff.",
      displayPosition = 10030,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   public int baseDelay = 100;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "500",
      label = "Throttling Retry Base Delay",
      description = "Base delay for the retry for throttling errors, in milliseconds. This value is doubled for each successive retry, up to the maximum backoff.",
      displayPosition = 10040,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   public int throttledBaseDelay = 500;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "20000",
      label = "Max Backoff",
      description = "Maximum time between retries, in milliseconds",
      displayPosition = 10050,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   public int maxBackoff = 20000;

   public RetryPolicy getRetryPolicy() {
      return new RetryPolicy(PredefinedRetryPolicies.DEFAULT_RETRY_CONDITION, new PredefinedBackoffStrategies.SDKDefaultBackoffStrategy(this.baseDelay, this.throttledBaseDelay, this.maxBackoff), this.maxErrorRetry, true);
   }
}
