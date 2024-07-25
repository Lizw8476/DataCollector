package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.event.handler.EventHandlerTask;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class EventHandlerTaskInjector implements Factory<EventHandlerTask> {
   public static final String EVENT_HANDLER_TASK = "event-handler-task";
   private EventHandlerTask eventHandlerTask;

   @Inject
   public EventHandlerTaskInjector(HttpServletRequest request) {
      this.eventHandlerTask = (EventHandlerTask)request.getServletContext().getAttribute("event-handler-task");
   }

   public EventHandlerTask provide() {
      return this.eventHandlerTask;
   }

   public void dispose(EventHandlerTask manager) {
   }
}
