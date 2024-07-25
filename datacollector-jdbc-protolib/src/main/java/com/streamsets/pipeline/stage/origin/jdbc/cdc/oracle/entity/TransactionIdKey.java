package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionIdKey {
   private final String txnId;
   private BigDecimal txnStartScn;
   private LocalDateTime txnStartTime;

   public TransactionIdKey(String txnId) {
      this.txnId = txnId;
   }

   public boolean equals(Object object) {
      return object != null && object instanceof TransactionIdKey && this.txnId.equals(((TransactionIdKey)object).txnId);
   }

   public int hashCode() {
      return this.txnId.hashCode();
   }

   public String getTxnId() {
      return this.txnId;
   }

   public BigDecimal getTxnStartScn() {
      return this.txnStartScn;
   }

   public TransactionIdKey setTxnStartScn(BigDecimal txnStartScn) {
      this.txnStartScn = txnStartScn;
      return this;
   }

   public LocalDateTime getTxnStartTime() {
      return this.txnStartTime;
   }

   public TransactionIdKey setTxnStartTime(LocalDateTime txnStartTime) {
      this.txnStartTime = txnStartTime;
      return this;
   }

   public String toString() {
      return "TransactionIdKey{txnId='" + this.txnId + '\'' + ", txnStartScn=" + this.txnStartScn + ", txnStartTime=" + this.txnStartTime + '}';
   }
}
