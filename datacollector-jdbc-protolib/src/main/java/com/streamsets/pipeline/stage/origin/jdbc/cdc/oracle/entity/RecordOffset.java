package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset.OracleCDCOffset;

public class RecordOffset {
   private final Record record;
   private final OracleCDCOffset offset;

   public RecordOffset(Record record, OracleCDCOffset offset) {
      this.record = record;
      this.offset = offset;
   }

   public Record getRecord() {
      return this.record;
   }

   public OracleCDCOffset getOffset() {
      return this.offset;
   }
}
