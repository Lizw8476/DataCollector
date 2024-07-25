package com.streamsets.pipeline.lib.maprstreams;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum MapRStreamsErrors implements ErrorCode {
   MAPRSTREAMS_01("Error getting metadata for topic '{}' from MapR Streams. Reason: {}"),
   MAPRSTREAMS_02("Cannot find metadata for topic '{}' from MapR Streams"),
   MAPRSTREAMS_20("Error writing data to the MapR Streams: {}"),
   MAPRSTREAMS_21("Wrong format of topic name: {}"),
   MAPRSTREAMS_22("Failed to create a stream '{}' : "),
   MAPRSTREAMS_23("Operation failed while getting streams data : {}");

   private final String msg;

   private MapRStreamsErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static MapRStreamsErrors[] $values() {
      return new MapRStreamsErrors[]{MAPRSTREAMS_01, MAPRSTREAMS_02, MAPRSTREAMS_20, MAPRSTREAMS_21, MAPRSTREAMS_22, MAPRSTREAMS_23};
   }
}
