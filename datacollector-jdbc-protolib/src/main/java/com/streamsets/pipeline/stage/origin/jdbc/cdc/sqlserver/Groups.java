package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   JDBC("JDBC"),
   TABLE("CDC"),
   CREDENTIALS("Credentials"),
   LEGACY("Legacy"),
   ADVANCED("Advanced");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{JDBC, TABLE, CREDENTIALS, LEGACY, ADVANCED};
   }
}
