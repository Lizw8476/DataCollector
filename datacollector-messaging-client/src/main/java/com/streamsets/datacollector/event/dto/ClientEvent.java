package com.streamsets.datacollector.event.dto;

import java.util.List;

public class ClientEvent {
   private final String eventId;
   private final List<String> destinations;
   private final boolean requiresAck;
   private final boolean isAckEvent;
   private final EventType eventType;
   private final Event event;
   private final String orgId;
   private final int eventTypeId;

   public ClientEvent(String eventId, List<String> destinations, boolean requiresAck, boolean isAckEvent, EventType eventType, Event event, String orgId) {
      this.eventId = eventId;
      this.destinations = destinations;
      this.requiresAck = requiresAck;
      this.eventType = eventType;
      this.eventTypeId = eventType.getValue();
      this.event = event;
      this.isAckEvent = isAckEvent;
      this.orgId = orgId;
   }

   public String getEventId() {
      return this.eventId;
   }

   public boolean isAckEvent() {
      return this.isAckEvent;
   }

   public List<String> getDestinations() {
      return this.destinations;
   }

   public boolean isRequiresAck() {
      return this.requiresAck;
   }

   public EventType getEventType() {
      return this.eventType;
   }

   public Event getEvent() {
      return this.event;
   }

   public String getOrgId() {
      return this.orgId;
   }

   public int getEventTypeId() {
      return this.eventTypeId;
   }
}
