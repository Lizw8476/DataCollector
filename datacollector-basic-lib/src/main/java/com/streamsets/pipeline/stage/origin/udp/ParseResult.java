package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.Collections;
import java.util.List;

public class ParseResult {
   private static final List EMPTY_LIST = Collections.emptyList();
   private final List records;
   private final OnRecordErrorException onRecordErrorException;

   public ParseResult(OnRecordErrorException onRecordErrorException) {
      this(EMPTY_LIST, onRecordErrorException);
   }

   public ParseResult(List records) {
      this(records, null);
   }

   private ParseResult(List records, OnRecordErrorException onRecordErrorException) {
      this.records = records;
      this.onRecordErrorException = onRecordErrorException;
   }

   public List getRecords() throws OnRecordErrorException {
      if (this.onRecordErrorException != null) {
         throw this.onRecordErrorException;
      } else {
         return this.records;
      }
   }
}
