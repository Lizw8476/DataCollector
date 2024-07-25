package com.streamsets.pipeline.stage.origin.lib;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum UDPDataFormat implements Label {
   NETFLOW("NetFlow"),
   SYSLOG("syslog"),
   COLLECTD("collectd");

   private final String label;

   private UDPDataFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UDPDataFormat[] $values() {
      return new UDPDataFormat[]{NETFLOW, SYSLOG, COLLECTD};
   }
}
