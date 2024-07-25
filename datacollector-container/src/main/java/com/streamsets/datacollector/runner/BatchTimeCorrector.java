package com.streamsets.datacollector.runner;

import java.util.concurrent.atomic.AtomicLong;

public class BatchTimeCorrector {
   private final AtomicLong batchAdjustmentTime = new AtomicLong();
   private final AtomicLong localIdleTime = new AtomicLong();
   private final AtomicLong remoteIdleTime = new AtomicLong();

   public void adjustBatchTime(long adjustment) {
      this.batchAdjustmentTime.addAndGet(adjustment);
   }

   public void incLocalIdleTime(long time) {
      this.localIdleTime.addAndGet(time);
   }

   public void incRemoteIdleTime(long time) {
      this.remoteIdleTime.addAndGet(time);
   }

   public long getBatchAdjustmentTime() {
      return this.batchAdjustmentTime.get();
   }

   public long getLocalIdleTime() {
      return this.localIdleTime.get();
   }

   public long getRemoteIdleTime() {
      return this.remoteIdleTime.get();
   }
}
