package com.streamsets.pipeline.stage.origin.tcp;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   TCP("TCP"),
   SYSLOG("Syslog"),
   DATA_FORMAT("Data Format"),
   TLS("TLS"),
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
      return new Groups[]{TCP, SYSLOG, DATA_FORMAT, TLS, NETFLOW_V9};
   }
}
