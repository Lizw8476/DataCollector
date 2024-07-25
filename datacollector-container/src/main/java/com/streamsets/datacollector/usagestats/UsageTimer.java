package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicLong;

public class UsageTimer {
   private static final Clock REAL_CLOCK = () -> {
      return System.currentTimeMillis();
   };
   private static final ThreadLocal CLOCK = ThreadLocal.withInitial(() -> {
      return REAL_CLOCK;
   });
   private String name;
   private AtomicLong accumulatedTime = new AtomicLong();
   private int multiplier;
   private long lastStart;

   private long timeNow() {
      return ((Clock)CLOCK.get()).timeNow();
   }

   public static Object doInStopTime(long time, Callable callable) throws Exception {
      Object var3;
      try {
         CLOCK.set(new StopTimeClock(time));
         var3 = callable.call();
      } finally {
         CLOCK.remove();
      }

      return var3;
   }

   public String getName() {
      return this.name;
   }

   public UsageTimer setName(String name) {
      this.name = name;
      return this;
   }

   public long getAccumulatedTime() {
      this.changeMultiplier(0);
      return this.accumulatedTime.get();
   }

   public UsageTimer setAccumulatedTime(long accumulatedTime) {
      this.accumulatedTime.set(accumulatedTime);
      this.lastStart = this.timeNow();
      return this;
   }

   @JsonIgnore
   public boolean isRunning() {
      return this.getMultiplier() > 0;
   }

   protected int getMultiplier() {
      return this.multiplier;
   }

   protected synchronized UsageTimer changeMultiplier(int count) {
      long now = this.timeNow();
      if (this.lastStart > 0L && this.isRunning()) {
         this.accumulatedTime.addAndGet((long)this.getMultiplier() * (now - this.lastStart));
      }

      this.multiplier += count;
      Preconditions.checkState(this.getMultiplier() >= 0, Utils.formatL("UsageTimer '{}' multiplier went negative", new Object[0]));
      this.lastStart = now;
      return this;
   }

   public UsageTimer start() {
      return this.changeMultiplier(1);
   }

   public synchronized boolean startIfNotRunning() {
      if (this.isRunning()) {
         return false;
      } else {
         this.start();
         return true;
      }
   }

   public UsageTimer stop() {
      return this.changeMultiplier(-1);
   }

   public synchronized boolean stopIfRunning() {
      if (!this.isRunning()) {
         return false;
      } else {
         this.stop();
         return true;
      }
   }

   public UsageTimer roll() {
      int multiplier;
      synchronized(this) {
         multiplier = this.getMultiplier();
         this.changeMultiplier(-multiplier);
      }

      return (new UsageTimer()).setName(this.getName()).changeMultiplier(multiplier);
   }

   public UsageTimer snapshot() {
      return (new UsageTimer()).setName(this.getName()).setAccumulatedTime(this.getAccumulatedTime());
   }

   public String toString() {
      return "UsageTimer{name='" + this.name + '\'' + ", accumulatedTime=" + this.accumulatedTime + '}';
   }

   @VisibleForTesting
   long getLastStart() {
      return this.lastStart;
   }

   private interface Clock {
      long timeNow();
   }

   private static class StopTimeClock implements Clock {
      private final long time;

      public StopTimeClock(long time) {
         this.time = time;
      }

      public long timeNow() {
         return this.time;
      }
   }
}
