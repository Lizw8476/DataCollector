package com.streamsets.datacollector.task;

public interface Task {
   String getName();

   void init();

   void run();

   void waitWhileRunning() throws InterruptedException;

   void stop();

   Status getStatus();

   public static enum Status {
      CREATED,
      INITIALIZED,
      RUNNING,
      STOPPED,
      ERROR;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{CREATED, INITIALIZED, RUNNING, STOPPED, ERROR};
      }
   }
}
