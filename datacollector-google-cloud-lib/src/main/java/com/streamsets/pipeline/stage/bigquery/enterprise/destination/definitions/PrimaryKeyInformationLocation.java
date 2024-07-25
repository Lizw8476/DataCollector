package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum PrimaryKeyInformationLocation implements Label {
   HEADER("JDBC Header"),
   TABLE("Specify for each table");

   private final String label;

   private PrimaryKeyInformationLocation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PrimaryKeyInformationLocation[] $values() {
      return new PrimaryKeyInformationLocation[]{HEADER, TABLE};
   }
}
