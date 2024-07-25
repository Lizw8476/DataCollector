package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error;

public class DisruptorError {
   private final String thread;
   private final Throwable throwable;

   public DisruptorError(String thread, Throwable throwable) {
      this.thread = thread;
      this.throwable = throwable;
   }

   public String getThread() {
      return this.thread;
   }

   public Throwable getThrowable() {
      return this.throwable;
   }
}
