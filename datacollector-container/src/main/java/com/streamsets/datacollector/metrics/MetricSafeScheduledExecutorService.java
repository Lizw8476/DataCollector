package com.streamsets.datacollector.metrics;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Delayed;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RunnableScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.jetbrains.annotations.NotNull;

public class MetricSafeScheduledExecutorService extends SafeScheduledExecutorService {
   static String KEY_MAX = "max";
   static String KEY_WAITING_COUNT = "waiting";
   static String KEY_PERIODIC_COUNT = "periodic";
   static String KEY_RUNNING_COUNT = "running";
   private final Map gaugeMap;

   public MetricSafeScheduledExecutorService(int corePoolSize, String name, MetricRegistry metricRegistry) {
      super(corePoolSize, name);
      this.gaugeMap = (Map)MetricsConfigurator.createFrameworkGauge(metricRegistry, "safe-executor." + name, "runtime", null).getValue();
      this.gaugeMap.put(KEY_RUNNING_COUNT, new AtomicInteger(0));
      this.gaugeMap.put(KEY_WAITING_COUNT, new AtomicInteger(0));
      this.gaugeMap.put(KEY_PERIODIC_COUNT, new AtomicInteger(0));
      this.gaugeMap.put(KEY_MAX, corePoolSize);
   }

   protected RunnableScheduledFuture decorateTask(Runnable runnable, RunnableScheduledFuture task) {
      return new MetricsTask(task);
   }

   protected RunnableScheduledFuture decorateTask(Callable callable, RunnableScheduledFuture task) {
      return new MetricsTask(task);
   }

   class MetricsTask implements RunnableScheduledFuture<Object> {
      private final RunnableScheduledFuture delegate;

      public MetricsTask(RunnableScheduledFuture delegate) {
         this.delegate = delegate;
         if (this.isPeriodic()) {
            ((AtomicInteger)MetricSafeScheduledExecutorService.this.gaugeMap.get(MetricSafeScheduledExecutorService.KEY_PERIODIC_COUNT)).incrementAndGet();
         } else {
            ((AtomicInteger)MetricSafeScheduledExecutorService.this.gaugeMap.get(MetricSafeScheduledExecutorService.KEY_WAITING_COUNT)).incrementAndGet();
         }

      }

      public boolean isPeriodic() {
         return this.delegate.isPeriodic();
      }

      public long getDelay(@NotNull TimeUnit unit) {
         return this.delegate.getDelay(unit);
      }

      public int compareTo(@NotNull Delayed o) {
         return this.delegate.compareTo(o);
      }

      public void run() {
         if (!this.isPeriodic()) {
            ((AtomicInteger)MetricSafeScheduledExecutorService.this.gaugeMap.get(MetricSafeScheduledExecutorService.KEY_WAITING_COUNT)).decrementAndGet();
         }

         ((AtomicInteger)MetricSafeScheduledExecutorService.this.gaugeMap.get(MetricSafeScheduledExecutorService.KEY_RUNNING_COUNT)).incrementAndGet();

         try {
            this.delegate.run();
         } finally {
            ((AtomicInteger)MetricSafeScheduledExecutorService.this.gaugeMap.get(MetricSafeScheduledExecutorService.KEY_RUNNING_COUNT)).decrementAndGet();
         }

      }

      public boolean cancel(boolean mayInterruptIfRunning) {
         if (this.isPeriodic()) {
            ((AtomicInteger)MetricSafeScheduledExecutorService.this.gaugeMap.get(MetricSafeScheduledExecutorService.KEY_PERIODIC_COUNT)).decrementAndGet();
         }

         return this.delegate.cancel(mayInterruptIfRunning);
      }

      public boolean isCancelled() {
         return this.delegate.isCancelled();
      }

      public boolean isDone() {
         return this.delegate.isDone();
      }

      public Object get() throws InterruptedException, ExecutionException {
         return this.delegate.get();
      }

      public Object get(long timeout, @NotNull TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
         return this.delegate.get(timeout, unit);
      }
   }
}
