package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.event.Event;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;

public class EventError {
   private final Event event;
   private final SourceOffset offset;
   private final Exception exception;

   public EventError(Event event, SourceOffset offset, Exception exception) {
      this.event = event;
      this.offset = offset;
      this.exception = exception;
   }

   public Event getEvent() {
      return this.event;
   }

   public Exception getException() {
      return this.exception;
   }

   public SourceOffset getOffset() {
      return this.offset;
   }
}
