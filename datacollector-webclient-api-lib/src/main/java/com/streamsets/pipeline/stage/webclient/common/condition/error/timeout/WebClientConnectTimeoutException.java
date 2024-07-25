package com.streamsets.pipeline.stage.webclient.common.condition.error.timeout;

public class WebClientConnectTimeoutException extends RuntimeException {
   public WebClientConnectTimeoutException(Throwable cause) {
      super(cause);
   }
}
