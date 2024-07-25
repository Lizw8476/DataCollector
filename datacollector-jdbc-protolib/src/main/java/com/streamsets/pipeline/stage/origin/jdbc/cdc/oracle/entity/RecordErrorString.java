package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.api.Record;

public class RecordErrorString {
   private final Record record;
   private final String errorString;

   public RecordErrorString(Record record, String errorString) {
      this.record = record;
      this.errorString = errorString;
   }

   public Record getRecord() {
      return this.record;
   }

   public String getErrorString() {
      return this.errorString;
   }
}
