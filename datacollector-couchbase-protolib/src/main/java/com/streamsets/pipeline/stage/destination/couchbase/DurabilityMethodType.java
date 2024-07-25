package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DurabilityMethodType implements Label {
   POLL_BASED("Poll-based"),
   DURABLE_WRITES("Durable Writes");

   private final String label;

   private DurabilityMethodType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DurabilityMethodType[] $values() {
      return new DurabilityMethodType[]{POLL_BASED, DURABLE_WRITES};
   }
}
