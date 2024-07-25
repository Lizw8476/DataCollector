package com.streamsets.datacollector.util;

import com.streamsets.pipeline.api.ErrorCode;

public class PipelineException extends ErrorCodeException {
   public PipelineException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
