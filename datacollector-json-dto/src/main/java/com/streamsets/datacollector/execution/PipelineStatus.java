package com.streamsets.datacollector.execution;

public enum PipelineStatus {
   EDITED(false),
   STARTING(true),
   STARTING_ERROR(true),
   START_ERROR(false),
   RUNNING(true),
   RUNNING_ERROR(true),
   RUN_ERROR(false),
   RETRY(true),
   FINISHING(true),
   FINISHED(false),
   KILLED(false),
   STOPPING(true),
   STOPPED(false),
   STOPPING_ERROR(true),
   STOP_ERROR(false),
   DISCONNECTING(true),
   DISCONNECTED(true),
   CONNECTING(true),
   CONNECT_ERROR(true),
   DELETED(false);

   private final boolean isActive;

   private PipelineStatus(boolean isActive) {
      this.isActive = isActive;
   }

   public boolean isActive() {
      return this.isActive;
   }

   public boolean isOneOf(PipelineStatus... statuses) {
      if (statuses == null) {
         return false;
      } else {
         PipelineStatus[] var2 = statuses;
         int var3 = statuses.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            PipelineStatus s = var2[var4];
            if (this == s) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static PipelineStatus[] $values() {
      return new PipelineStatus[]{EDITED, STARTING, STARTING_ERROR, START_ERROR, RUNNING, RUNNING_ERROR, RUN_ERROR, RETRY, FINISHING, FINISHED, KILLED, STOPPING, STOPPED, STOPPING_ERROR, STOP_ERROR, DISCONNECTING, DISCONNECTED, CONNECTING, CONNECT_ERROR, DELETED};
   }
}
