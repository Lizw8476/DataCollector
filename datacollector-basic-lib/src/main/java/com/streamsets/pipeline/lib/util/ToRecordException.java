package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class ToRecordException extends StageException {
   public ToRecordException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
