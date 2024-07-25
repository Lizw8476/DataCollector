package com.streamsets.pipeline.stage.webclient.common.condition.error.status;

public class WebClientStatusException extends RuntimeException {
   private final int code;

   public WebClientStatusException(int code) {
      this.code = code;
   }

   public int getCode() {
      return this.code;
   }
}
