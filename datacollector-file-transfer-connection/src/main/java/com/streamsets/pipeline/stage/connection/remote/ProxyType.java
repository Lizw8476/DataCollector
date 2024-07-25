package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ProxyType implements Label {
   HTTP("HTTP"),
   SOCKS("Socks");

   private final String label;

   private ProxyType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ProxyType[] $values() {
      return new ProxyType[]{HTTP, SOCKS};
   }
}
