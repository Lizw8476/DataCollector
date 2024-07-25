package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.time;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class TransactionAlarm extends LogMinerAlarm {
   private long referenceInstant = System.currentTimeMillis();

   public TransactionAlarm(OracleCDCOriginRealm realm) {
      super(realm);
   }

   protected long threshold() {
      return (long)this.realm.getConfiguration().tuning.evictionCheckFrequency;
   }

   protected boolean forever() {
      return false;
   }
}
