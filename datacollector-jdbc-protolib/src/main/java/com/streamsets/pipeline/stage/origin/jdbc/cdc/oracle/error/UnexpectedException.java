package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error;

public class UnexpectedException extends Exception {
   public UnexpectedException(String message, Exception cause) {
      super(message, cause);
   }
}
