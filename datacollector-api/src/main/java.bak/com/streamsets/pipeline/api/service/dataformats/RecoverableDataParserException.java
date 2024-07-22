package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;

public class RecoverableDataParserException extends DataParserException {
   private final Record unparsedRecord;

   public RecoverableDataParserException(Record unparsedRecord, ErrorCode errorCode, Object... params) {
      super(errorCode, params);
      this.unparsedRecord = unparsedRecord;
   }

   public Record getUnparsedRecord() {
      return this.unparsedRecord;
   }
}
