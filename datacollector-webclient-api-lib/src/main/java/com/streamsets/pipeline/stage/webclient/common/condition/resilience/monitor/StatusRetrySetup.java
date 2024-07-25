package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

import com.streamsets.pipeline.stage.webclient.common.domain.StatusActionValues;
import com.streamsets.pipeline.stage.webclient.common.domain.StatusFailureActionValues;

public class StatusRetrySetup extends RetrySetup {
   private final StatusActionValues action;
   private final StatusFailureActionValues failure;

   public StatusRetrySetup(StatusActionValues action, long backoff, long retries, StatusFailureActionValues failure) {
      super(backoff, retries);
      this.action = action;
      this.failure = failure;
   }

   public StatusActionValues getAction() {
      return this.action;
   }

   public StatusFailureActionValues getFailure() {
      return this.failure;
   }
}
