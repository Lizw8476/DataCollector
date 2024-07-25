package com.streamsets.datacollector.util;

import com.streamsets.pipeline.api.ErrorCode;

public class ObserverException extends ErrorCodeException {
   public ObserverException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
