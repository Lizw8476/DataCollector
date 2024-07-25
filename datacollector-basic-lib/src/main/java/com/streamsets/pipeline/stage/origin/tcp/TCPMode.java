package com.streamsets.pipeline.stage.origin.tcp;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TCPMode implements Label {
   NETFLOW("NetFlow"),
   SYSLOG("syslog"),
   DELIMITED_RECORDS("Separated records"),
   CHARACTER_BASED_LENGTH_FIELD("Character data with length prefix"),
   FLUME_AVRO_IPC("Flume Avro IPC Server");

   private final String label;

   private TCPMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TCPMode[] $values() {
      return new TCPMode[]{NETFLOW, SYSLOG, DELIMITED_RECORDS, CHARACTER_BASED_LENGTH_FIELD, FLUME_AVRO_IPC};
   }
}
