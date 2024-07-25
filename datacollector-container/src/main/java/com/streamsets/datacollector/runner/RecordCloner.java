package com.streamsets.datacollector.runner;

import com.streamsets.datacollector.record.EventRecordImpl;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;

public class RecordCloner {
   private final boolean recordByRef;

   public RecordCloner(boolean recordByRef) {
      this.recordByRef = recordByRef;
   }

   public RecordImpl cloneRecordIfNeeded(Record record) {
      return this.recordByRef ? (RecordImpl)record : ((RecordImpl)record).clone();
   }

   public EventRecordImpl cloneEventIfNeeded(EventRecord record) {
      return this.recordByRef ? (EventRecordImpl)record : ((EventRecordImpl)record).clone();
   }
}
