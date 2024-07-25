package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.Record;

public class PostgresCDCExtendedRecord {
   private final Record record;
   private final LogSequenceNumberWrapper logSequenceNumber;
   private final String nextLogSequenceNumber;

   public PostgresCDCExtendedRecord(Record record, LogSequenceNumberWrapper logSequenceNumber, String nextLogSequenceNumber) {
      this.record = record;
      this.logSequenceNumber = logSequenceNumber;
      this.nextLogSequenceNumber = nextLogSequenceNumber;
   }

   public Record getRecord() {
      return this.record;
   }

   public LogSequenceNumberWrapper getLogSequenceNumber() {
      return this.logSequenceNumber;
   }

   public String getNextLogSequenceNumber() {
      return this.nextLogSequenceNumber;
   }
}
