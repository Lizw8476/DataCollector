package com.streamsets.pipeline.stage.webclient.common.condition.error.timeout;

public class WebClientRequestTimeoutException extends RuntimeException {
   public WebClientRequestTimeoutException(Throwable cause) {
      super(cause);
   }
}
