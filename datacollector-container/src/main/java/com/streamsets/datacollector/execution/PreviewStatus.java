package com.streamsets.datacollector.execution;

public enum PreviewStatus {
   CREATED(false),
   VALIDATING(true),
   VALID(false),
   INVALID(false),
   VALIDATION_ERROR(false),
   STARTING(true),
   START_ERROR(false),
   RUNNING(true),
   RUN_ERROR(false),
   FINISHING(true),
   FINISHED(false),
   CANCELLING(true),
   CANCELLED(false),
   TIMING_OUT(true),
   TIMED_OUT(false);

   private final boolean isActive;

   private PreviewStatus(boolean isActive) {
      this.isActive = isActive;
   }

   public boolean isActive() {
      return this.isActive;
   }

   // $FF: synthetic method
   private static PreviewStatus[] $values() {
      return new PreviewStatus[]{CREATED, VALIDATING, VALID, INVALID, VALIDATION_ERROR, STARTING, START_ERROR, RUNNING, RUN_ERROR, FINISHING, FINISHED, CANCELLING, CANCELLED, TIMING_OUT, TIMED_OUT};
   }
}
