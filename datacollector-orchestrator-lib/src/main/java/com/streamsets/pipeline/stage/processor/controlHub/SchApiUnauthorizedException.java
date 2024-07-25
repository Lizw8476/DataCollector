package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;

public class SchApiUnauthorizedException extends StageException {
   private Record record;
   private long maxRequestCompletionSecs;

   public SchApiUnauthorizedException(ErrorCode errorCode, Record record, long maxRequestCompletionSecs) {
      super(errorCode, new Object[0]);
      this.record = record;
      this.maxRequestCompletionSecs = maxRequestCompletionSecs;
   }

   public Record getRecord() {
      return this.record;
   }

   public long getMaxRequestCompletionSecs() {
      return this.maxRequestCompletionSecs;
   }
}
