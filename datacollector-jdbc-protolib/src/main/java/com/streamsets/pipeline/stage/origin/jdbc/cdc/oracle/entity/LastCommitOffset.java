package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LastCommitOffset {
   private BigDecimal scn;
   private int sequence;
   private String txnId;
   private LocalDateTime localDateTime;

   public LastCommitOffset(BigDecimal scn, int sequence, String txnId, LocalDateTime localDateTime) {
      this.scn = scn;
      this.sequence = sequence;
      this.txnId = txnId;
      this.localDateTime = localDateTime;
   }

   public BigDecimal getScn() {
      return this.scn;
   }

   public LastCommitOffset setScn(BigDecimal scn) {
      this.scn = scn;
      return this;
   }

   public int getSequence() {
      return this.sequence;
   }

   public LastCommitOffset setSequence(int sequence) {
      this.sequence = sequence;
      return this;
   }

   public String getTxnId() {
      return this.txnId;
   }

   public LastCommitOffset setTxnId(String txnId) {
      this.txnId = txnId;
      return this;
   }

   public LocalDateTime getLocalDateTime() {
      return this.localDateTime;
   }

   public LastCommitOffset setLocalDateTime(LocalDateTime localDateTime) {
      this.localDateTime = localDateTime;
      return this;
   }
}
