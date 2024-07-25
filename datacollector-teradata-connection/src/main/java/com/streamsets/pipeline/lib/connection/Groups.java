package com.streamsets.pipeline.lib.connection;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   DESTINATION("Databricks Delta Lake"),
   STAGE("Staging"),
   STAGE_ADVANCED("Staging Advanced"),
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
      return new Groups[]{DESTINATION, STAGE, STAGE_ADVANCED, DATA, DATA_DEFAULTS};
   }
}
