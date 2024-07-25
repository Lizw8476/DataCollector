package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum TransactionState {
   RUNNING,
   EVICTED;

   // $FF: synthetic method
   private static TransactionState[] $values() {
      return new TransactionState[]{RUNNING, EVICTED};
   }
}
