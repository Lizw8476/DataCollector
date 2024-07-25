package com.streamsets.pipeline.lib;

public class ControlHubApiException extends Exception {
   private final String message;
   private final Exception exception;

   public ControlHubApiException(String message, Exception exception) {
      this.message = message;
      this.exception = exception;
   }

   public String getMessage() {
      return this.message;
   }

   public Exception getException() {
      return this.exception;
   }
}
