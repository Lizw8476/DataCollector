package com.streamsets.pipeline.stage.common.deltalake;

import com.streamsets.pipeline.api.Label;

public enum DatabricksDeltaLakeGroups implements Label {
   DESTINATION("Databricks Delta Lake"),
   STAGE("Staging"),
   STAGE_ADVANCED("Staging Advanced"),
   DATA("Data"),
   DATA_DEFAULTS("Data Defaults");

   private final String label;

   private DatabricksDeltaLakeGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DatabricksDeltaLakeGroups[] $values() {
      return new DatabricksDeltaLakeGroups[]{DESTINATION, STAGE, STAGE_ADVANCED, DATA, DATA_DEFAULTS};
   }
}
