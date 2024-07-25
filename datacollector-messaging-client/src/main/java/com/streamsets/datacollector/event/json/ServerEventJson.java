package com.streamsets.datacollector.event.json;

public class ServerEventJson {
   private String eventId;
   private String from;
   private boolean requiresAck;
   private boolean isAckEvent;
   private int eventTypeId;
   private String payload;
   private long receivedTime;
   private String orgId;

   public String getEventId() {
      return this.eventId;
   }

   public void setEventId(String eventId) {
      this.eventId = eventId;
   }

   public String getFrom() {
      return this.from;
   }

   public void setFrom(String from) {
      this.from = from;
   }

   public boolean isRequiresAck() {
      return this.requiresAck;
   }

   public void setRequiresAck(boolean requiresAck) {
      this.requiresAck = requiresAck;
   }

   public boolean isAckEvent() {
      return this.isAckEvent;
   }

   public void setAckEvent(boolean isAckEvent) {
      this.isAckEvent = isAckEvent;
   }

   public int getEventTypeId() {
      return this.eventTypeId;
   }

   public void setEventTypeId(int eventTypeId) {
      this.eventTypeId = eventTypeId;
   }

   public String getPayload() {
      return this.payload;
   }

   public void setPayload(String payload) {
      this.payload = payload;
   }

   public long getReceivedTime() {
      return this.receivedTime;
   }

   public void setReceivedTime(long receivedTime) {
      this.receivedTime = receivedTime;
   }

   public String getOrgId() {
      return this.orgId;
   }

   public void setOrgId(String orgId) {
      this.orgId = orgId;
   }
}
