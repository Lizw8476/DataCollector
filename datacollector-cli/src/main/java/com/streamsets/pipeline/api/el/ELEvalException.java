package com.streamsets.pipeline.api.el;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class ELEvalException extends StageException {
   public ELEvalException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
