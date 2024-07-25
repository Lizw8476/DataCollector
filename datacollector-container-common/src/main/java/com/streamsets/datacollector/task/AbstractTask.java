package com.streamsets.datacollector.task;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractTask implements Task {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractTask.class);
   private static final Map<Status, Set<Status>> VALID_TRANSITIONS;
   private static final String STATE_ERROR_MSG = "Current status is '{}'";
   private final String name;
   private final CountDownLatch latch;
   private volatile Task.Status status;

   public AbstractTask(String name) {
      this.name = (String)Preconditions.checkNotNull(name, "name cannot be null");
      this.setStatus(Task.Status.CREATED);
      this.latch = new CountDownLatch(1);
   }

   public String getName() {
      return this.name;
   }

   public final synchronized void init() {
      Preconditions.checkState((VALID_TRANSITIONS.get(this.getStatus())).contains(Task.Status.INITIALIZED), Utils.formatL("Current status is '{}'", new Object[]{this.getStatus()}));

      try {
         long start = System.currentTimeMillis();
         LOG.debug("Task '{}' initializing", this.getName());
         this.setStatus(Task.Status.INITIALIZED);
         this.initTask();
         LOG.debug("Task '{}' initialized in {}", this.getName(), DurationFormatUtils.formatDuration(System.currentTimeMillis() - start, "H:m:s.S", true));
      } catch (RuntimeException var3) {
         LOG.warn("Task '{}' failed to initialize, {}, calling stopTask() and going into ERROR", new Object[]{this.getName(), var3.toString(), var3});
         this.safeStop(Task.Status.ERROR);
         throw var3;
      }
   }

   public final synchronized void run() {
      Preconditions.checkState((VALID_TRANSITIONS.get(this.getStatus())).contains(Task.Status.RUNNING), Utils.formatL("Current status is '{}'", new Object[]{this.getStatus()}));
      this.setStatus(Task.Status.RUNNING);

      try {
         long start = System.currentTimeMillis();
         LOG.debug("Task '{}' starting", this.getName());
         this.runTask();
         LOG.debug("Task '{}' started running in {}", this.getName(), DurationFormatUtils.formatDuration(System.currentTimeMillis() - start, "H:m:s.S", true));
      } catch (RuntimeException var3) {
         LOG.warn("Task '{}' failed to start, {}, calling stopTask() and going into ERROR", new Object[]{this.getName(), var3.toString(), var3});
         this.safeStop(Task.Status.ERROR);
         throw var3;
      }
   }

   public final synchronized void stop() {
      Preconditions.checkState((VALID_TRANSITIONS.get(this.getStatus())).contains(Task.Status.STOPPED), Utils.formatL("Current status is '{}'", new Object[]{this.getStatus()}));
      if (this.getStatus() != Task.Status.STOPPED) {
         LOG.debug("Task '{}' stopping", this.getName());
         this.safeStop(Task.Status.STOPPED);
      }

   }

   private void safeStop(Task.Status endStatus) {
      Task.Status priorStatus = this.getStatus();

      try {
         this.setStatus(endStatus);
         this.stopTask();
         LOG.debug("Task '{}' stopped from status '{}'", this.getName(), priorStatus);
      } catch (RuntimeException var4) {
         LOG.warn("Task '{}' failed to stop properly, {}", new Object[]{this.getName(), var4.toString(), var4});
         this.setStatus(Task.Status.ERROR);
      }

   }

   private void setStatus(Task.Status status) {
      if (this.status == Task.Status.RUNNING) {
         this.latch.countDown();
      }

      this.status = status;
   }

   public Task.Status getStatus() {
      return this.status;
   }

   public void waitWhileRunning() throws InterruptedException {
      Preconditions.checkState(this.getStatus() == Task.Status.RUNNING || this.getStatus() == Task.Status.STOPPED, Utils.formatL("Current status is '{}'", new Object[]{this.getStatus()}));
      if (this.getStatus() == Task.Status.RUNNING) {
         this.latch.await();
      }

   }

   public String toString() {
      return Utils.format("{}[status='{}']", new Object[]{this.getName(), this.getStatus()});
   }

   protected void initTask() {
   }

   protected void runTask() {
   }

   protected void stopTask() {
   }

   static {
      VALID_TRANSITIONS = ImmutableMap.of(Task.Status.CREATED, ImmutableSet.of(Task.Status.INITIALIZED), Task.Status.INITIALIZED, ImmutableSet.of(Task.Status.RUNNING, Task.Status.STOPPED), Task.Status.RUNNING, ImmutableSet.of(Task.Status.STOPPED), Task.Status.STOPPED, ImmutableSet.of(Task.Status.STOPPED, Task.Status.INITIALIZED), Task.Status.ERROR, ImmutableSet.of());
   }
}
