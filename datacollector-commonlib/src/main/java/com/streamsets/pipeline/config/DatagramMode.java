package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DatagramMode implements Label {
   NETFLOW("NetFlow"),
   SYSLOG("syslog"),
   COLLECTD("collectd"),
   RAW_DATA("Raw/Separated data");

   private final String label;

   private DatagramMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DatagramMode[] $values() {
      return new DatagramMode[]{NETFLOW, SYSLOG, COLLECTD, RAW_DATA};
   }
}
