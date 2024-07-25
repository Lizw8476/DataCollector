package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum TransactionStart {
   EXPLICIT,
   IMPLICIT;

   // $FF: synthetic method
   private static TransactionStart[] $values() {
      return new TransactionStart[]{EXPLICIT, IMPLICIT};
   }
}
