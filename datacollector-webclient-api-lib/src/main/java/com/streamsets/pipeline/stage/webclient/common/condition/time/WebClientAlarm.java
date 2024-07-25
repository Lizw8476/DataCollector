package com.streamsets.pipeline.stage.webclient.common.condition.time;

import com.streamsets.pipeline.stage.webclient.common.constant.RuntimeConstants;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class WebClientAlarm {
   protected final WebClientRealm realm;
   private long referenceInstant = System.currentTimeMillis();

   public WebClientAlarm(WebClientRealm realm) {
      this.realm = realm;
   }

   protected long threshold() {
      return (long)this.realm.getMaxBatchWaitTime();
   }

   public long remaining() {
      return this.forever() ? RuntimeConstants.MAX_BATCH_WAIT_TIME_CHECK : Math.max(RuntimeConstants.MAX_BATCH_WAIT_TIME_EXTRA, this.threshold() - (System.currentTimeMillis() - this.referenceInstant));
   }

   public boolean forever() {
      return this.threshold() == -1L;
   }

   public void reset() {
      this.set(System.currentTimeMillis());
   }

   private void set(long instant) {
      this.referenceInstant = instant;
   }

   public long probe() {
      return this.forever() ? RuntimeConstants.MAX_BATCH_WAIT_TIME_PROBE : Math.min(RuntimeConstants.MAX_BATCH_WAIT_TIME_PROBE, (long)this.realm.getMaxBatchWaitTime());
   }

   public boolean beep() {
      boolean beep = false;
      if (!this.forever()) {
         long instant = System.currentTimeMillis();
         if (instant - this.referenceInstant > this.threshold()) {
            this.set(instant);
            beep = true;
         }
      }

      return beep;
   }
}
