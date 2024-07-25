package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

public class ParsingTimeoutException extends Exception {
   public ParsingTimeoutException(Throwable cause) {
      super(cause);
   }
}
