package com.streamsets.pipeline.stage.origin.mysql;

public enum ErrorEventType {
   CONNECT("[at {}] Connected to server {} with client position {}:{}"),
   CONNECTION_FAILURE("[at {}] Unexpected connection error with client at position {}:{}: {}"),
   COMMUNICATION_FAILURE("[at {}] Unexpected communication error with client at position {}:{}: {}"),
   EVENT_DESERIALIZATION_FAILURE("[at {}] Error deserializing event with client at position {}:{}: {}"),
   DISCONNECT("[at {}] Disconnected from server {} with client at position {}:{}");

   private final String message;

   private ErrorEventType(String message) {
      this.message = message;
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static ErrorEventType[] $values() {
      return new ErrorEventType[]{CONNECT, CONNECTION_FAILURE, COMMUNICATION_FAILURE, EVENT_DESERIALIZATION_FAILURE, DISCONNECT};
   }
}
