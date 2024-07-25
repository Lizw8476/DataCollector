package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Label;

public enum PostgresSSLMode implements Label {
   DISABLED("Disabled", "disable"),
   REQUIRED("Required", "require"),
   VERIFY_CA("Verify CA", "verify-ca"),
   VERIFY_FULL("Verify Full", "verify-full");

   private final String label;
   private final String mode;

   private PostgresSSLMode(String label, String mode) {
      this.label = label;
      this.mode = mode;
   }

   public String getLabel() {
      return this.label;
   }

   public String getMode() {
      return this.mode;
   }

   // $FF: synthetic method
   private static PostgresSSLMode[] $values() {
      return new PostgresSSLMode[]{DISABLED, REQUIRED, VERIFY_CA, VERIFY_FULL};
   }
}
