package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   CDC("Oracle CDC"),
   JDBC("JDBC"),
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
      return new Groups[]{CDC, JDBC, CREDENTIALS, LEGACY, ADVANCED};
   }
}
