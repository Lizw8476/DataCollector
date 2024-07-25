package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum EvictedTransactionValues implements Label {
   FORWARD("Send Transaction Operations to Pipeline"),
   DISCARD("Discard Transaction Operations"),
   ERROR("Send Transaction Operations to Error"),
   ABORT("Abort Pipeline");

   private final String label;

   private EvictedTransactionValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EvictedTransactionValues[] $values() {
      return new EvictedTransactionValues[]{FORWARD, DISCARD, ERROR, ABORT};
   }
}
