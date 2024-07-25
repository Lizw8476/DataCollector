package com.streamsets.datacollector.task;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CompositeTask extends AbstractTask {
   private static final Logger LOG = LoggerFactory.getLogger(CompositeTask.class);
   private final List<Task> subTasks;
   private int initedTaskIndex;
   private final boolean monitorSubTasksStatus;
   private Thread monitorThread;

   public CompositeTask(String name, List<Task> subTasks, boolean monitorSubTasksStatus) {
      super(name);
      this.subTasks = ImmutableList.copyOf(subTasks);
      this.monitorSubTasksStatus = monitorSubTasksStatus;
   }

   protected void initTask() {
      for(this.initedTaskIndex = 0; this.initedTaskIndex < this.subTasks.size(); ++this.initedTaskIndex) {
         (this.subTasks.get(this.initedTaskIndex)).init();
      }

   }

   protected void runTask() {
      Iterator<Task> var1 = this.subTasks.iterator();

      while(var1.hasNext()) {
         Task subTask = var1.next();
         subTask.run();
      }

      if (this.monitorSubTasksStatus) {
         LOG.debug("'{}' creating subTasks status monitor thread", this.getName());
         this.monitorThread = new Thread(Utils.format("CompositeTask '{}' monitor thread", new Object[]{this.getName()})) {
            public void run() {
               while(CompositeTask.this.getStatus() == Task.Status.RUNNING) {
                  Iterator<Task> var1 = CompositeTask.this.subTasks.iterator();

                  while(var1.hasNext()) {
                     Task subTask = (Task)var1.next();
                     if (subTask.getStatus() != Task.Status.RUNNING && CompositeTask.this.getStatus() == Task.Status.RUNNING) {
                        CompositeTask.LOG.warn("'{}' status monitor thread detected that subTask '{}' is not running anymore, stopping", this.getName(), subTask.getName());
                        CompositeTask.this.stopTask();
                        CompositeTask.this.stop();
                     }
                  }

                  ThreadUtil.sleep(50L);
               }

            }
         };
         this.monitorThread.setDaemon(true);
         this.monitorThread.start();
      }

   }

   protected void stopTask() {
      --this.initedTaskIndex;

      while(this.initedTaskIndex >= 0) {
         ((Task)this.subTasks.get(this.initedTaskIndex)).stop();
         --this.initedTaskIndex;
      }

   }

   public void waitWhileRunning() throws InterruptedException {
      Iterator var1 = this.subTasks.iterator();

      while(var1.hasNext()) {
         Task subTask = (Task)var1.next();
         subTask.waitWhileRunning();
      }

   }

   @VisibleForTesting
   public List<Task> getSubTasks() {
      return Collections.unmodifiableList(this.subTasks);
   }

   public String toString() {
      List names = new ArrayList(this.subTasks.size());
      Iterator var2 = this.subTasks.iterator();

      while(var2.hasNext()) {
         Task subTask = (Task)var2.next();
         names.add(subTask.getName());
      }

      return Utils.format("{}[subTasks='{}' status='{}']", new Object[]{this.getName(), names, this.getStatus()});
   }
}
