package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum NullColumnValues implements Label {
   FORWARD("Send Empty Column"),
   DISCARD("Discard Column");

   private final String label;

   private NullColumnValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static NullColumnValues[] $values() {
      return new NullColumnValues[]{FORWARD, DISCARD};
   }
}
