package com.streamsets.datacollector.runner;

import com.codahale.metrics.ExponentiallyDecayingReservoir;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ResourceControlledScheduledExecutor {
   private static final long DELAY_MINIMUM = 5000L;
   private static final Logger LOG = LoggerFactory.getLogger(ResourceControlledScheduledExecutor.class);
   private final SafeScheduledExecutorService scheduledExecutorService;
   private final List tasks;

   public ResourceControlledScheduledExecutor(float maxCpuConsumption) {
      this(maxCpuConsumption, 5000L);
   }

   public ResourceControlledScheduledExecutor(final float maxCpuConsumption, final long minimumDelay) {
      this.tasks = new CopyOnWriteArrayList();
      Utils.checkArgument(maxCpuConsumption > 0.0F, "Max CPU Consumption cannot be less than zero");
      this.scheduledExecutorService = new SafeScheduledExecutorService(2, "ResourceControlledScheduledExecutor");
      this.scheduledExecutorService.scheduleAndForget(new Runnable() {
         private final ExponentiallyDecayingReservoir decayingReservoir = new ExponentiallyDecayingReservoir();

         public void run() {
            long start = System.currentTimeMillis();
            boolean anyThrewError = false;
            Iterator var4 = ResourceControlledScheduledExecutor.this.tasks.iterator();

            while(var4.hasNext()) {
               Runnable task = (Runnable)var4.next();

               try {
                  task.run();
               } catch (Throwable var7) {
                  anyThrewError = true;
                  ResourceControlledScheduledExecutor.LOG.error("Task " + task + " had error: " + var7, var7);
               }
            }

            long delay = minimumDelay;
            if (!ResourceControlledScheduledExecutor.this.tasks.isEmpty()) {
               this.decayingReservoir.update(System.currentTimeMillis() - start);
               delay = ResourceControlledScheduledExecutor.calculateDelay(this.decayingReservoir.getSnapshot().getMedian(), (double)maxCpuConsumption);
            }

            if (anyThrewError) {
               delay = Math.max(delay, TimeUnit.MINUTES.toMillis(1L));
            } else if (delay < minimumDelay) {
               delay = minimumDelay;
            }

            try {
               ResourceControlledScheduledExecutor.this.scheduledExecutorService.scheduleAndForget(this, delay, TimeUnit.MILLISECONDS);
            } catch (RejectedExecutionException var8) {
               if (!ResourceControlledScheduledExecutor.this.scheduledExecutorService.isShutdown()) {
                  throw var8;
               }
            }

         }
      }, 10L, TimeUnit.MILLISECONDS);
   }

   public void submit(Runnable runnable) {
      this.tasks.add(runnable);
   }

   public void shutdown() {
      this.scheduledExecutorService.shutdown();
   }

   @VisibleForTesting
   static long calculateDelay(double average, double maxCpuConsumption) {
      return (long)(average / maxCpuConsumption) - (long)average;
   }
}
