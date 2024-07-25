package com.streamsets.datacollector.thycotic;

public class ThycoticRuntimeException extends RuntimeException {
   private static final long serialVersionUID = 4740101490866377945L;

   public ThycoticRuntimeException(String message) {
      super(message);
   }

   public ThycoticRuntimeException(String message, Throwable cause) {
      super(message, cause);
   }

   public ThycoticRuntimeException(Exception e) {
      super(e);
   }
}
