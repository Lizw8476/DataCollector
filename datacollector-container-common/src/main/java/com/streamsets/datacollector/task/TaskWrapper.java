package com.streamsets.datacollector.task;

import javax.inject.Inject;

public class TaskWrapper implements Task {
   private Task task;

   @Inject
   public TaskWrapper(Task task) {
      this.task = task;
   }

   public String getName() {
      return this.task.getName();
   }

   public Task.Status getStatus() {
      return this.task.getStatus();
   }

   public void init() {
      this.task.init();
   }

   public void run() {
      this.task.run();
   }

   public void stop() {
      this.task.stop();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.task.waitWhileRunning();
   }

   public Task getTask() {
      return this.task;
   }
}
