package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.Label;

public enum RecordContentsValues implements Label {
   TRANSACTION("Transaction"),
   OPERATION("Operation");

   private final String label;

   private RecordContentsValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RecordContentsValues[] $values() {
      return new RecordContentsValues[]{TRANSACTION, OPERATION};
   }
}
