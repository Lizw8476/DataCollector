package com.streamsets.datacollector.lineage;

import com.streamsets.pipeline.api.lineage.LineageEvent;
import java.util.Queue;

public interface LineagePublisherDelegator {
   void publishLineageEvent(LineageEvent var1);

   public static class NoopDelegator implements LineagePublisherDelegator {
      public void publishLineageEvent(LineageEvent event) {
      }
   }

   public static class TaskDelegator implements LineagePublisherDelegator {
      private final LineagePublisherTask task;

      public TaskDelegator(LineagePublisherTask task) {
         this.task = task;
      }

      public void publishLineageEvent(LineageEvent event) {
         this.task.publishEvent(event);
      }
   }

   public static class ListDelegator implements LineagePublisherDelegator {
      private final Queue events;

      public ListDelegator(Queue events) {
         this.events = events;
      }

      public void publishLineageEvent(LineageEvent event) {
         this.events.add(event);
      }
   }
}
