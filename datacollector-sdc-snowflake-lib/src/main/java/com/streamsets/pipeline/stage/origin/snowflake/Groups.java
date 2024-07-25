package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   DESTINATION("Snowflake Connection Info"),
   TABLE_DEFINITION("Snowflake"),
   STAGE("Staging"),
   STAGE_ADVANCED("Staging Advanced"),
   FILE_FORMAT("Staging File Format"),
   DATA_FORMAT("Data Format"),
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
      return new Groups[]{DESTINATION, TABLE_DEFINITION, STAGE, STAGE_ADVANCED, FILE_FORMAT, DATA_FORMAT, DATA_DEFAULTS};
   }
}
