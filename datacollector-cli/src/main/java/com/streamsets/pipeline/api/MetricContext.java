package com.streamsets.pipeline.api;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import java.util.Comparator;
import java.util.concurrent.Callable;
import java.util.function.Function;

public interface MetricContext {
   MetricRegistry getMetrics();

   Timer createTimer(String var1);

   /** @deprecated */
   @Deprecated
   default Object localIdleCall(Callable callable, String msg, Object... msgArgs) {
      return this.localIdleCall(callable, (t) -> {
         return true;
      }, msg, msgArgs);
   }

   /** @deprecated */
   @Deprecated
   default Object remoteIdleCall(Callable callable, String msg, Object... msgArgs) {
      return this.remoteIdleCall(callable, (t) -> {
         return true;
      }, msg, msgArgs);
   }

   Object localIdleCall(Callable var1, Function var2, String var3, Object... var4);

   Object remoteIdleCall(Callable var1, Function var2, String var3, Object... var4);

   Timer getTimer(String var1);

   Meter createMeter(String var1);

   Meter getMeter(String var1);

   Counter createCounter(String var1);

   Counter getCounter(String var1);

   Histogram createHistogram(String var1);

   Histogram getHistogram(String var1);

   Gauge createGauge(String var1);

   Gauge createGauge(String var1, Comparator var2);

   Gauge getGauge(String var1);
}
