package com.streamsets.pipeline.stage.webclient.common.condition.error.timeout;

public class WebClientInvokeTimeoutException extends RuntimeException {
   public WebClientInvokeTimeoutException(Throwable cause) {
      super(cause);
   }
}
