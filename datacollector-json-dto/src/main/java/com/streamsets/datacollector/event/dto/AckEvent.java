package com.streamsets.datacollector.event.dto;

public class AckEvent implements Event {
   private AckEventStatus ackEventStatus;
   private String message;

   public AckEvent() {
   }

   public AckEvent(AckEventStatus ackEventStatus, String message) {
      this.ackEventStatus = ackEventStatus;
      this.message = message;
   }

   public AckEventStatus getAckEventStatus() {
      return this.ackEventStatus;
   }

   public void setAckEventStatus(AckEventStatus ackEventStatus) {
      this.ackEventStatus = ackEventStatus;
   }

   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }
}
