package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum EvictionReason {
   TRANSACTION,
   OPERATION;

   // $FF: synthetic method
   private static EvictionReason[] $values() {
      return new EvictionReason[]{TRANSACTION, OPERATION};
   }
}
