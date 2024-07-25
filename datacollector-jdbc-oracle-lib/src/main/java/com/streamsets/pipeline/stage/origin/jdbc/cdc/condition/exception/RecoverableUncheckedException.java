package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

public class RecoverableUncheckedException extends RuntimeException {
   public RecoverableUncheckedException() {
   }

   public RecoverableUncheckedException(String message) {
      super(message);
   }

   public RecoverableUncheckedException(String message, Throwable cause) {
      super(message, cause);
   }

   public RecoverableUncheckedException(Throwable cause) {
      super(cause);
   }

   public RecoverableUncheckedException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
      super(message, cause, enableSuppression, writableStackTrace);
   }
}
