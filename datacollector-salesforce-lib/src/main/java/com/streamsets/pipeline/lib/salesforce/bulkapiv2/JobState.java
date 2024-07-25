package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum JobState {
   Open(false, false),
   UploadComplete(true, false),
   InProgress(true, false),
   JobComplete(false, true),
   Aborted(false, true),
   Failed(false, true);

   private final boolean running;
   private final boolean finished;

   private JobState(boolean running, boolean finished) {
      this.running = running;
      this.finished = finished;
   }

   public boolean isRunning() {
      return this.running;
   }

   public boolean isFinished() {
      return this.finished;
   }

   // $FF: synthetic method
   private static JobState[] $values() {
      return new JobState[]{Open, UploadComplete, InProgress, JobComplete, Aborted, Failed};
   }
}
