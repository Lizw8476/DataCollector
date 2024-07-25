package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

public enum WalRecordType {
   TRANSACTION_BEGIN,
   TRANSACTION_END,
   OPERATION;

   // $FF: synthetic method
   private static WalRecordType[] $values() {
      return new WalRecordType[]{TRANSACTION_BEGIN, TRANSACTION_END, OPERATION};
   }
}
