package com.streamsets.pipeline.lib.parser;

public class ParserRuntimeException extends RuntimeException {
   public ParserRuntimeException() {
   }

   public ParserRuntimeException(String message) {
      super(message);
   }

   public ParserRuntimeException(String message, Throwable cause) {
      super(message, cause);
   }

   public ParserRuntimeException(Throwable cause) {
      super(cause);
   }
}
