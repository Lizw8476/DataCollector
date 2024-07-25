package com.streamsets.datacollector.event.json;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class DynamicPreviewEventJson implements EventJson {
   private List beforeActions;
   private List beforeActionsEventTypeIds;
   private PipelinePreviewEventJson previewEvent;
   private int previewEventTypeId;
   private List afterActions;
   private List afterActionsEventTypeIds;

   public List getBeforeActions() {
      return this.beforeActions;
   }

   public void setBeforeActions(List beforeActions) {
      this.beforeActions = beforeActions;
   }

   public List getBeforeActionsEventTypeIds() {
      return this.beforeActionsEventTypeIds;
   }

   public void setBeforeActionsEventTypeIds(List beforeActionsEventTypeIds) {
      this.beforeActionsEventTypeIds = beforeActionsEventTypeIds;
   }

   public PipelinePreviewEventJson getPreviewEvent() {
      return this.previewEvent;
   }

   public void setPreviewEvent(PipelinePreviewEventJson previewEvent) {
      this.previewEvent = previewEvent;
   }

   public int getPreviewEventTypeId() {
      return this.previewEventTypeId;
   }

   public void setPreviewEventTypeId(int previewEventTypeId) {
      this.previewEventTypeId = previewEventTypeId;
   }

   public List getAfterActions() {
      return this.afterActions;
   }

   public void setAfterActions(List afterActions) {
      this.afterActions = afterActions;
   }

   public List getAfterActionsEventTypeIds() {
      return this.afterActionsEventTypeIds;
   }

   public void setAfterActionsEventTypeIds(List afterActionsEventTypeIds) {
      this.afterActionsEventTypeIds = afterActionsEventTypeIds;
   }

   public static class Builder {
      private final Map<Integer, List<EventJson>> beforeEventTypeIdsToEvents = new LinkedHashMap();
      private final Map<Integer, List<EventJson>> afterEventTypeIdsToEvents = new LinkedHashMap();
      private PipelinePreviewEventJson previewEvent;
      private int previewEventTypeId = Integer.MIN_VALUE;

      public void setPreviewEvent(PipelinePreviewEventJson previewEvent, int previewEventTypeId) {
         this.previewEvent = previewEvent;
         this.previewEventTypeId = previewEventTypeId;
      }

      public void addBeforeAction(EventJson beforeEvent, int eventTypeId) {
         this.beforeEventTypeIdsToEvents.computeIfAbsent(eventTypeId, (id) -> {
            return new LinkedList();
         });
         ((List)this.beforeEventTypeIdsToEvents.get(eventTypeId)).add(beforeEvent);
      }

      public void addAfterAction(EventJson afterEvent, int eventTypeId) {
         this.afterEventTypeIdsToEvents.computeIfAbsent(eventTypeId, (id) -> {
            return new LinkedList();
         });
         ((List)this.afterEventTypeIdsToEvents.get(eventTypeId)).add(afterEvent);
      }

      public DynamicPreviewEventJson build() {
         DynamicPreviewEventJson returnEvent = new DynamicPreviewEventJson();
         LinkedList beforeEvents = new LinkedList();
         LinkedList beforeEventsTypeIds = new LinkedList();
         LinkedList afterEvents = new LinkedList();
         LinkedList afterEventsTypeIds = new LinkedList();
         this.beforeEventTypeIdsToEvents.forEach((typeId, events) -> {
            events.forEach((event) -> {
               beforeEvents.add(event);
               beforeEventsTypeIds.add(typeId);
            });
         });
         this.afterEventTypeIdsToEvents.forEach((typeId, events) -> {
            events.forEach((event) -> {
               afterEvents.add(event);
               afterEventsTypeIds.add(typeId);
            });
         });
         if (this.previewEvent != null && this.previewEventTypeId != Integer.MIN_VALUE) {
            returnEvent.setPreviewEvent(this.previewEvent);
            returnEvent.setPreviewEventTypeId(this.previewEventTypeId);
            returnEvent.setBeforeActions(beforeEvents);
            returnEvent.setBeforeActionsEventTypeIds(beforeEventsTypeIds);
            returnEvent.setAfterActions(afterEvents);
            returnEvent.setAfterActionsEventTypeIds(afterEventsTypeIds);
            return returnEvent;
         } else {
            throw new IllegalStateException("The preview event itself has not been set in the DynamicPreviewEventJson Builder");
         }
      }
   }
}
