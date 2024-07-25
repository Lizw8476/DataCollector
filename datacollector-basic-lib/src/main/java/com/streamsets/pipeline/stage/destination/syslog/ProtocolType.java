package com.streamsets.pipeline.stage.destination.syslog;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ProtocolType implements Label {
   UDP("UDP"),
   TCP("TCP");

   private final String label;

   private ProtocolType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ProtocolType[] $values() {
      return new ProtocolType[]{UDP, TCP};
   }
}
