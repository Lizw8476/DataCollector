package com.streamsets.datacollector.http;

public class ServerNotYetRunningException extends Exception {
   public ServerNotYetRunningException(String message) {
      super(message);
   }
}
