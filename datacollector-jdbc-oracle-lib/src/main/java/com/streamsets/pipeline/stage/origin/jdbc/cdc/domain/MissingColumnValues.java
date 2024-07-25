package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum MissingColumnValues implements Label {
   FORWARD("Send Empty Column"),
   DISCARD("Discard Column");

   private final String label;

   private MissingColumnValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MissingColumnValues[] $values() {
      return new MissingColumnValues[]{FORWARD, DISCARD};
   }
}
