package com.streamsets.pipeline.api;

public class InvalidFieldPathException extends IllegalArgumentException {
   public InvalidFieldPathException(String message) {
      super(message);
   }

   public InvalidFieldPathException(String message, Throwable cause) {
      super(message, cause);
   }
}
