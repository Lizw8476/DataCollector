package com.streamsets.datacollector.record;

import com.streamsets.pipeline.api.EventRecord;

public class EventRecordImpl extends RecordImpl implements EventRecord {
   public EventRecordImpl(String type, int version, String stageCreator, String recordSourceId, byte[] raw, String rawMime) {
      super(stageCreator, recordSourceId, raw, rawMime);
      this.addStageToStagePath(stageCreator);
      this.createTrackingId();
      this.setEventAtributes(type, version);
   }

   private EventRecordImpl(RecordImpl record) {
      super(record);
   }

   private void setEventAtributes(String type, int version) {
      this.getHeader().setAttribute("sdc.event.type", type);
      this.getHeader().setAttribute("sdc.event.version", String.valueOf(version));
      this.getHeader().setAttribute("sdc.event.creation_timestamp", String.valueOf(System.currentTimeMillis()));
   }

   public EventRecordImpl clone() {
      return new EventRecordImpl(this);
   }

   public String getEventType() {
      return this.getHeader().getAttribute("sdc.event.type");
   }

   public String getEventVersion() {
      return this.getHeader().getAttribute("sdc.event.version");
   }

   public String getEventCreationTimestamp() {
      return this.getHeader().getAttribute("sdc.event.creation_timestamp");
   }
}
