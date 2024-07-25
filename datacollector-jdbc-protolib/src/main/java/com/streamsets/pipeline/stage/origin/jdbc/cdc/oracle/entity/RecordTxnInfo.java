package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.api.Record;
import java.time.LocalDateTime;

public class RecordTxnInfo {
   private final Record record;
   private final String txnId;
   private final LocalDateTime txnStartTime;

   public RecordTxnInfo(Record record, String txnId, LocalDateTime txnStartTime) {
      this.record = record;
      this.txnId = txnId;
      this.txnStartTime = txnStartTime;
   }

   public Record getRecord() {
      return this.record;
   }

   public String getTxnId() {
      return this.txnId;
   }

   public LocalDateTime getTxnStartTime() {
      return this.txnStartTime;
   }
}
