package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum ColumnMode implements Label {
   REQUIRED("Required"),
   NULLABLE("Nullable"),
   REPEATED("Repeated");

   private final String label;

   private ColumnMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ColumnMode[] $values() {
      return new ColumnMode[]{REQUIRED, NULLABLE, REPEATED};
   }
}
