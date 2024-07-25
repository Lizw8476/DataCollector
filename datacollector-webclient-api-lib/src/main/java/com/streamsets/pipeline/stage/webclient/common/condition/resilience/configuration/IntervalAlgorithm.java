package com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration;

import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.WebClientRetry;

public abstract class IntervalAlgorithm {
   private static final double TENTH_ROOT_OF_ONE_HUNDRED = 1.585;

   public static Long constant(WebClientRetry retry) {
      return retry.backoffTime();
   }

   public static Long linear(WebClientRetry retry) {
      return retry.waitTime() + retry.backoffTime();
   }

   public static Long exponential(WebClientRetry retry) {
      return retry.waitTime() == 0L ? retry.backoffTime() : (long)((double)retry.waitTime() * 1.585);
   }
}
