package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

public class TimeoutRetry implements WebClientRetry {
   private final TimeoutRetrySetup setup;
   private final TimeoutRetryState state;

   public TimeoutRetry(TimeoutRetrySetup setup, TimeoutRetryState state) {
      this.setup = setup;
      this.state = state;
   }

   public long backoffTime() {
      return this.setup.getBackoff();
   }

   public long waitTime() {
      return this.state.getWait();
   }

   public TimeoutRetrySetup getSetup() {
      return this.setup;
   }

   public TimeoutRetryState getState() {
      return this.state;
   }
}
