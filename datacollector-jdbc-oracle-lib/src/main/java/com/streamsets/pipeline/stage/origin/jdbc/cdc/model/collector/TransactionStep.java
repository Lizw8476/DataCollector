package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum TransactionStep {
   START,
   APPLY,
   ROLLBACK,
   COMMIT;

   // $FF: synthetic method
   private static TransactionStep[] $values() {
      return new TransactionStep[]{START, APPLY, ROLLBACK, COMMIT};
   }
}
