package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

public abstract class RetryState {
   private long retries = 0L;
   private long wait = 0L;

   public long getRetries() {
      return this.retries;
   }

   public long getWait() {
      return this.wait;
   }

   public long updateRetries() {
      return (long)(this.retries++);
   }

   public long updateWait(long wait) {
      this.wait = wait;
      return this.wait;
   }
}
