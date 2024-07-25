package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;

public class OnRecordErrorException extends StageException {
   private final transient Record record;

   public OnRecordErrorException(ErrorCode errorCode, Object... params) {
      this(null, errorCode, params);
   }

   public OnRecordErrorException(Record record, ErrorCode errorCode, Object... params) {
      super(errorCode, params);
      this.record = record;
   }

   public Record getRecord() {
      return this.record;
   }
}
