package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum EventType {
   RECORD,
   EVICTION,
   EVENT,
   NOTICE;

   // $FF: synthetic method
   private static EventType[] $values() {
      return new EventType[]{RECORD, EVICTION, EVENT, NOTICE};
   }
}
