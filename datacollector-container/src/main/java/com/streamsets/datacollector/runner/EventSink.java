package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.Interceptor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class EventSink {
   private final Map eventRecords = new ConcurrentHashMap();
   private final Map interceptors = new HashMap();

   public void registerInterceptorsForStage(String stage, List interceptors) {
      Preconditions.checkState(!this.interceptors.containsKey(stage), Utils.format("Interceptors for stage '{}' already registered", new Object[]{stage}));
      this.interceptors.put(stage, interceptors);
   }

   public void addEvent(String stage, EventRecord event) {
      Queue events = (Queue)this.eventRecords.computeIfAbsent(stage, (k) -> {
         return new ConcurrentLinkedQueue();
      });
      events.add(event);
   }

   public List getStageEventsAsEventRecords(String stage) throws StageException {
      Preconditions.checkState(this.interceptors.containsKey(stage), Utils.format("No interceptors registered for stage '{}'", new Object[]{stage}));
      return this.intercept(new ArrayList((Collection)this.eventRecords.getOrDefault(stage, new ConcurrentLinkedQueue())), (List)this.interceptors.get(stage));
   }

   public List getStageEvents(String stage) throws StageException {
      List eventRecords = this.getStageEventsAsEventRecords(stage);
      List records = new LinkedList();
      if (eventRecords != null) {
         records.addAll(eventRecords);
      }

      return records;
   }

   public void clear() {
      this.eventRecords.clear();
   }

   private List intercept(List records, List interceptors) throws StageException {
      Interceptor interceptor;
      for(Iterator var3 = interceptors.iterator(); var3.hasNext(); records = interceptor.intercept(records)) {
         interceptor = (Interceptor)var3.next();
      }

      return records;
   }
}
