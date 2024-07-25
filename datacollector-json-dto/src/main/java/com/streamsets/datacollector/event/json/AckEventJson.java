package com.streamsets.datacollector.event.json;

public final class AckEventJson implements EventJson {
   private AckEventStatusJson ackEventStatus;
   private String message;

   public AckEventStatusJson getAckEventStatus() {
      return this.ackEventStatus;
   }

   public void setAckEventStatus(AckEventStatusJson ackEventStatus) {
      this.ackEventStatus = ackEventStatus;
   }

   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }
}
