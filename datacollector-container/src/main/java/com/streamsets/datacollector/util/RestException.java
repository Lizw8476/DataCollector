package com.streamsets.datacollector.util;

import com.streamsets.pipeline.api.ErrorCode;

public class RestException extends ErrorCodeException {
   public RestException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
