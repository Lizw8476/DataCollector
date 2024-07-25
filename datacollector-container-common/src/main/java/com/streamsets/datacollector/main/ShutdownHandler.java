package com.streamsets.datacollector.main;

import com.streamsets.datacollector.task.Task;
import org.slf4j.Logger;

public class ShutdownHandler implements Runnable {
   private final Logger finalLog;
   private final Task task;
   private final ShutdownStatus shutdownStatus;

   public ShutdownHandler(Logger finalLog, Task task, ShutdownStatus shutdownStatus) {
      this.finalLog = finalLog;
      this.task = task;
      this.shutdownStatus = shutdownStatus;
   }

   public void run() {
      this.finalLog.debug("Stopping, reason: requested");
      this.task.stop();
   }

   void setExistStatus(int status) {
      this.shutdownStatus.setExitStatus(status);
   }

   public static class ShutdownStatus {
      private int exitStatus = 0;

      public int getExitStatus() {
         return this.exitStatus;
      }

      public void setExitStatus(int exitStatus) {
         this.exitStatus = exitStatus;
      }
   }
}
