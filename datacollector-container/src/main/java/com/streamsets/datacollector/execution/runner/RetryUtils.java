package com.streamsets.datacollector.execution.runner;

import com.streamsets.pipeline.api.impl.Utils;

public class RetryUtils {
   private static final int[] RETRY_BACKOFF_SECS = new int[]{15, 30, 60, 120, 240, 300};

   private RetryUtils() {
   }

   public static long getNextRetryTimeStamp(int retryAttempt, long currentTime) {
      Utils.checkState(retryAttempt != 0, "Retry attempt cannot be 0");
      if (retryAttempt - 1 >= RETRY_BACKOFF_SECS.length) {
         retryAttempt = RETRY_BACKOFF_SECS.length - 1;
      } else {
         --retryAttempt;
      }

      return currentTime + (long)(RETRY_BACKOFF_SECS[retryAttempt] * 1000);
   }
}
