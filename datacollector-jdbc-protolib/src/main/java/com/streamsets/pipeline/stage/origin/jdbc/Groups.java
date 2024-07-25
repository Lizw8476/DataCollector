package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   JDBC("JDBC"),
   CREDENTIALS("Credentials"),
   CDC("Change Data Capture"),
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
      return new Groups[]{JDBC, CREDENTIALS, CDC, LEGACY, ADVANCED};
   }
}
