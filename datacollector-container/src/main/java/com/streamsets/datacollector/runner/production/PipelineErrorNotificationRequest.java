package com.streamsets.datacollector.runner.production;

public class PipelineErrorNotificationRequest {
   private final Throwable throwable;

   public PipelineErrorNotificationRequest(Throwable throwable) {
      this.throwable = throwable;
   }

   public Throwable getThrowable() {
      return this.throwable;
   }
}
