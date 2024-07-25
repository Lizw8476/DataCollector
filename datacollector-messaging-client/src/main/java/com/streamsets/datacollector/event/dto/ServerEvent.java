package com.streamsets.datacollector.event.dto;

import com.streamsets.pipeline.api.impl.Utils;

public class ServerEvent {
   private String eventId;
   private String from;
   private boolean requiresAck;
   private boolean isAckEvent;
   private Event event;
   private long receivedTime;
   private EventType eventType;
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

   public void setEventTypeId(int eventTypeId) {
      this.eventType = EventType.fromValue(eventTypeId);
   }

   public EventType getEventType() {
      return this.eventType;
   }

   public Event getEvent() {
      return this.event;
   }

   public void setEvent(Event event) {
      this.event = event;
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

   public String toString() {
      return Utils.format("Server Event id: {}, type: {}, isRequiresAck: {}, isAckEvent: {}, from: {}", new Object[]{this.eventId, this.eventType, this.requiresAck, this.isAckEvent, this.from});
   }
}
