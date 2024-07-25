package com.streamsets.datacollector.restapi.rbean.lang;

public class DefException extends RuntimeException {
   public DefException(String message) {
      super(message);
   }

   public DefException(String message, Throwable cause) {
      super(message, cause);
   }

   public DefException(Throwable cause) {
      super(cause);
   }
}
