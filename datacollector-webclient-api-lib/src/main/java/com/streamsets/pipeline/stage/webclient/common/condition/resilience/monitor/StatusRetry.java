package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

public class StatusRetry implements WebClientRetry {
   private final StatusRetrySetup setup;
   private final StatusRetryState state;

   public StatusRetry(StatusRetrySetup setup, StatusRetryState state) {
      this.setup = setup;
      this.state = state;
   }

   public long backoffTime() {
      return this.setup.getBackoff();
   }

   public long waitTime() {
      return this.state.getWait();
   }

   public StatusRetrySetup getSetup() {
      return this.setup;
   }

   public StatusRetryState getState() {
      return this.state;
   }
}
