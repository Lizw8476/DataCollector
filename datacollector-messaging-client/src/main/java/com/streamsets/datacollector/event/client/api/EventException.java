package com.streamsets.datacollector.event.client.api;

public class EventException extends Exception {
   public EventException(String msg) {
      super(msg);
   }

   public EventException(String msg, Throwable cause) {
      super(msg, cause);
   }
}
