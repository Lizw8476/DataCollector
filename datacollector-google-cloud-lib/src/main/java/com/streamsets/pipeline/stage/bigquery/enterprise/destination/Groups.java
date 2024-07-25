package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   DESTINATION("Google BigQuery"),
   TABLE_DEFINITION("Table Definition"),
   STAGE("Staging"),
   STAGE_ADVANCED("Staging Advanced"),
   FILE_FORMAT("Staging File Format"),
   DATA("Data"),
   DATA_DEFAULTS("Data Defaults");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{DESTINATION, TABLE_DEFINITION, STAGE, STAGE_ADVANCED, FILE_FORMAT, DATA, DATA_DEFAULTS};
   }
}
