package com.streamsets.pipeline.api.ext.json;

public class JsonException extends RuntimeException {
   public JsonException(String message, Throwable cause) {
      super(message, cause);
   }

   public JsonException(String message) {
      super(message);
   }
}
