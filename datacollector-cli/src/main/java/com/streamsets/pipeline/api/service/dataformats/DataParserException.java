package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class DataParserException extends StageException {
   public DataParserException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
