package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.time;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class BatchAlarm extends LogMinerAlarm {
   private long referenceInstant = System.currentTimeMillis();

   public BatchAlarm(OracleCDCOriginRealm realm) {
      super(realm);
   }

   protected long threshold() {
      return (long)this.realm.getMaxBatchWaitTime();
   }

   protected boolean forever() {
      return this.realm.getMaxBatchWaitTime() == -1;
   }
}
