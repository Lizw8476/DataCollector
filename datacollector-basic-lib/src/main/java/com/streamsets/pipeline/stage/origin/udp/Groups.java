package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   UDP("UDP"),
   SYSLOG("syslog"),
   COLLECTD("collectd"),
   RAW_DATA("Raw/Separated data"),
   NETFLOW_V9("NetFlow 9");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{UDP, SYSLOG, COLLECTD, RAW_DATA, NETFLOW_V9};
   }
}
