package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum TransactionDuration {
   ACTIVE,
   IDLE,
   LONG;

   // $FF: synthetic method
   private static TransactionDuration[] $values() {
      return new TransactionDuration[]{ACTIVE, IDLE, LONG};
   }
}
