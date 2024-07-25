package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

public abstract class RetrySetup {
   private final long backoff;
   private final long retries;

   public RetrySetup(long backoff, long retries) {
      this.backoff = backoff;
      this.retries = retries;
   }

   public long getBackoff() {
      return this.backoff;
   }

   public long getRetries() {
      return this.retries;
   }
}
