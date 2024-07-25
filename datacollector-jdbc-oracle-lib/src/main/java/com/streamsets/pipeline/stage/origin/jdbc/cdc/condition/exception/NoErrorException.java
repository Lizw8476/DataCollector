package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

public class NoErrorException extends Exception {
   public NoErrorException() {
      super("You can safely ignore this exception. It was raised just for troubleshooting.");
   }
}
