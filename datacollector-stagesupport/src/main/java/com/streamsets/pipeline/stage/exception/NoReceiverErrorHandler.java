package com.streamsets.pipeline.stage.exception;

public class NoReceiverErrorHandler extends RuntimeException {
   public NoReceiverErrorHandler(String message) {
      super(message);
   }
}
