package com.streamsets.pipeline.stage.util.http;

public enum TimeoutType {
   UNKNOWN(null, "Unknown timeout reason", "Timeout Unknown"),
   CONNECTION("connect timed out", "Connection timeout", "Timeout Connection"),
   READ("Read timed out", "Read timeout", "Timeout Read"),
   REQUEST("Timeout waiting for task", "Request timeout", "Timeout Request"),
   RECORD("Timeout waiting for record response", "Record processing timeout", "Timeout Process"),
   NONE(null, null, null);

   private final String message;
   private final String reason;
   private final String metricsMessage;

   private TimeoutType(String message, String reason, String metricsMessage) {
      this.message = message;
      this.reason = reason;
      this.metricsMessage = metricsMessage;
   }

   public String getMessage() {
      return this.message;
   }

   public String getReason() {
      return this.reason;
   }

   public String getMetricsMessage() {
      return this.metricsMessage;
   }

   // $FF: synthetic method
   private static TimeoutType[] $values() {
      return new TimeoutType[]{UNKNOWN, CONNECTION, READ, REQUEST, RECORD, NONE};
   }
}
