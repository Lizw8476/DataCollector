package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.time;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import java.util.concurrent.TimeUnit;

public abstract class LogMinerAlarm {
   private static final long ONE_HOUR;
   protected final OracleCDCOriginRealm realm;
   private long referenceInstant = System.currentTimeMillis();

   public LogMinerAlarm(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   protected abstract long threshold();

   protected abstract boolean forever();

   private void set(long instant) {
      this.referenceInstant = instant;
   }

   public boolean beep() {
      boolean beep = false;
      if (!this.forever()) {
         long instant = System.currentTimeMillis();
         if (instant >= this.referenceInstant) {
            if (instant - this.referenceInstant > this.threshold()) {
               this.set(instant);
               beep = true;
            }
         } else if (instant + ONE_HOUR - this.referenceInstant > this.threshold()) {
            this.set(instant);
            beep = true;
         }
      }

      return beep;
   }

   static {
      ONE_HOUR = TimeUnit.HOURS.toMillis(1L);
   }
}
