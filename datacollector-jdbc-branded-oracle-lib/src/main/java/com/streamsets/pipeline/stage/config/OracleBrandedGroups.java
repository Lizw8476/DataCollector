package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OracleBrandedGroups implements Label {
   JDBC("JDBC"),
   TABLE("Tables"),
   CREDENTIALS("Credentials"),
   LEGACY("Legacy Drivers"),
   ADVANCED("Advanced"),
   DATA("Data"),
   ENCRYPTION("SSL/TLS Encryption");

   private final String label;

   private OracleBrandedGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OracleBrandedGroups[] $values() {
      return new OracleBrandedGroups[]{JDBC, TABLE, CREDENTIALS, LEGACY, ADVANCED, DATA, ENCRYPTION};
   }
}
