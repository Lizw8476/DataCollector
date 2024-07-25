package com.streamsets.pipeline.api;

public interface EventRecord extends Record {
   String TYPE = "sdc.event.type";
   String VERSION = "sdc.event.version";
   String CREATION_TIMESTAMP = "sdc.event.creation_timestamp";

   String getEventType();

   String getEventVersion();

   String getEventCreationTimestamp();
}
