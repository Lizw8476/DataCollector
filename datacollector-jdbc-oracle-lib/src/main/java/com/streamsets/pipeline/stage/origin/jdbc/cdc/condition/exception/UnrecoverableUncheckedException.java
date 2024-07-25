package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

public class UnrecoverableUncheckedException extends RuntimeException {
   public UnrecoverableUncheckedException() {
   }

   public UnrecoverableUncheckedException(String message) {
      super(message);
   }

   public UnrecoverableUncheckedException(String message, Throwable cause) {
      super(message, cause);
   }

   public UnrecoverableUncheckedException(Throwable cause) {
      super(cause);
   }

   public UnrecoverableUncheckedException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
      super(message, cause, enableSuppression, writableStackTrace);
   }
}
