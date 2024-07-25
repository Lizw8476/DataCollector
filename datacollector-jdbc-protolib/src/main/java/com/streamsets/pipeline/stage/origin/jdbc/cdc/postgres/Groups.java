package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   CDC("PostgreSQL CDC"),
   JDBC("JDBC"),
   CREDENTIALS("Credentials"),
   LEGACY("Legacy"),
   ADVANCED("Advanced"),
   ENCRYPTION("Encryption");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{CDC, JDBC, CREDENTIALS, LEGACY, ADVANCED, ENCRYPTION};
   }
}
