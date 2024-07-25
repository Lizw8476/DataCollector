package com.streamsets.datacollector.runner;

import com.codahale.metrics.Histogram;
import com.streamsets.datacollector.util.ContainerError;
import java.util.List;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jetbrains.annotations.NotNull;

public class RunnerPool {
   private final PriorityBlockingQueue queue;
   private final RuntimeStats runtimeStats;
   private final Histogram histogram;
   private final AtomicBoolean destroyed;

   public RunnerPool(List runners, RuntimeStats runtimeStats, Histogram histogram) {
      this.queue = new PriorityBlockingQueue(runners.size());
      runners.forEach((runner) -> {
         this.queue.add(new QueueItem(runner));
      });
      this.runtimeStats = runtimeStats;
      this.runtimeStats.setTotalRunners((long)this.queue.size());
      this.runtimeStats.setAvailableRunners((long)this.queue.size());
      this.histogram = histogram;
      this.destroyed = new AtomicBoolean(false);
   }

   public Object getRunner() throws PipelineRuntimeException {
      this.validateNotDestroyed();

      Object var1;
      try {
         var1 = ((QueueItem)this.queue.take()).runner;
      } catch (InterruptedException var5) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0801, new Object[]{var5});
      } finally {
         this.runtimeStats.setAvailableRunners((long)this.queue.size());
         this.histogram.update(this.queue.size());
      }

      return var1;
   }

   public Object getIdleRunner(long idleTime) {
      QueueItem item = (QueueItem)this.queue.poll();
      if (item == null) {
         return null;
      } else if (System.currentTimeMillis() - item.timestamp < idleTime) {
         this.queue.add(item);
         return null;
      } else {
         return item.runner;
      }
   }

   public void returnRunner(Object runner) throws PipelineRuntimeException {
      this.validateNotDestroyed();
      this.queue.add(new QueueItem(runner));
      this.runtimeStats.setAvailableRunners((long)this.queue.size());
      this.histogram.update(this.queue.size());
   }

   public void destroy() throws PipelineRuntimeException {
      this.destroyed.set(true);
      if ((long)this.queue.size() < this.runtimeStats.getTotalRunners()) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0802, new Object[]{this.queue.size(), this.runtimeStats.getTotalRunners()});
      }
   }

   private void validateNotDestroyed() throws PipelineRuntimeException {
      if (this.destroyed.get()) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0803, new Object[]{this.queue.size(), this.runtimeStats.getTotalRunners()});
      }
   }

   private static class QueueItem implements Comparable<QueueItem> {
      long timestamp;
      Object runner;

      QueueItem(Object runner) {
         this.runner = runner;
         this.timestamp = System.currentTimeMillis();
      }

      public int compareTo(@NotNull QueueItem other) {
         return (int)(this.timestamp - other.timestamp);
      }
   }
}
