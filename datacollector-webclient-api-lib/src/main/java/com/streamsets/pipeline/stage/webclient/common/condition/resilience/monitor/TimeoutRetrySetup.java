package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutActionValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutFailureActionValues;

public class TimeoutRetrySetup extends RetrySetup {
   private final int timeout;
   private final TimeoutActionValues action;
   private final TimeoutFailureActionValues failure;

   public TimeoutRetrySetup(int timeout, TimeoutActionValues action, long backoff, long retries, TimeoutFailureActionValues failure) {
      super(backoff, retries);
      this.timeout = timeout;
      this.action = action;
      this.failure = failure;
   }

   public int getTimeout() {
      return this.timeout;
   }

   public TimeoutActionValues getAction() {
      return this.action;
   }

   public TimeoutFailureActionValues getFailure() {
      return this.failure;
   }
}
