package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

public class RecoverableException extends Exception {
   public RecoverableException() {
   }

   public RecoverableException(String message) {
      super(message);
   }

   public RecoverableException(String message, Throwable cause) {
      super(message, cause);
   }

   public RecoverableException(Throwable cause) {
      super(cause);
   }

   public RecoverableException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
      super(message, cause, enableSuppression, writableStackTrace);
   }
}
