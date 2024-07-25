package com.streamsets.datacollector.metering;

public class TelemetryException extends RuntimeException {
   public TelemetryException(String message) {
      super(message);
   }

   public TelemetryException(String message, Throwable cause) {
      super(message, cause);
   }

   public TelemetryException(Throwable cause) {
      super(cause);
   }
}
