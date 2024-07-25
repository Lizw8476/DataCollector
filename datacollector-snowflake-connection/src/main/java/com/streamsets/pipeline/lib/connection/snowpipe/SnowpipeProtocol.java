package com.streamsets.pipeline.lib.connection.snowpipe;

import com.streamsets.pipeline.api.Label;

public enum SnowpipeProtocol implements Label {
   HTTP("http"),
   HTTPS("https");

   private final String label;

   private SnowpipeProtocol(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowpipeProtocol[] $values() {
      return new SnowpipeProtocol[]{HTTP, HTTPS};
   }
}
