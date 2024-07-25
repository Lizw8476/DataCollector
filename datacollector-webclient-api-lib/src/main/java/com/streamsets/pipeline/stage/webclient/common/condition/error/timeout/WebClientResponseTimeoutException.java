package com.streamsets.pipeline.stage.webclient.common.condition.error.timeout;

public class WebClientResponseTimeoutException extends RuntimeException {
   public WebClientResponseTimeoutException(Throwable cause) {
      super(cause);
   }
}
