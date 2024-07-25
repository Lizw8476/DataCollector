package com.streamsets.pipeline.stage.destination.snowflake.definitions;

import com.streamsets.pipeline.api.Label;

public enum PrimaryKeyInformationLocation implements Label {
   HEADER("JDBC Header"),
   SNOWFLAKE("Snowflake"),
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
      return new PrimaryKeyInformationLocation[]{HEADER, SNOWFLAKE, TABLE};
   }
}
