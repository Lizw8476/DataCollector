package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Label;

public enum TransactionIsolationLevel implements Label {
   DEFAULT("Database default"),
   TRANSACTION_READ_COMMITTED("Read committed"),
   TRANSACTION_READ_UNCOMMITTED("Read uncommitted"),
   TRANSACTION_REPEATABLE_READ("Repeatable read"),
   TRANSACTION_SERIALIZABLE("Serializable");

   private String label;

   private TransactionIsolationLevel(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TransactionIsolationLevel[] $values() {
      return new TransactionIsolationLevel[]{DEFAULT, TRANSACTION_READ_COMMITTED, TRANSACTION_READ_UNCOMMITTED, TRANSACTION_REPEATABLE_READ, TRANSACTION_SERIALIZABLE};
   }
}
