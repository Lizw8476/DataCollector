package com.streamsets.pipeline.stage.destination.jdbc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   JDBC("JDBC"),
   CREDENTIALS("Credentials"),
   LEGACY("Legacy Drivers"),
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
      return new Groups[]{JDBC, CREDENTIALS, LEGACY, ADVANCED};
   }
}
