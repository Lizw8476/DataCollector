package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.Label;

public enum OracleSSLMode implements Label {
   DISABLED("Disabled", "disable"),
   REQUIRED("Required", "require"),
   VERIFY_CA("Verify CA", "verify-ca"),
   VERIFY_FULL("Verify Full", "verify-full");

   private final String label;
   private final String mode;

   private OracleSSLMode(String label, String mode) {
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
   private static OracleSSLMode[] $values() {
      return new OracleSSLMode[]{DISABLED, REQUIRED, VERIFY_CA, VERIFY_FULL};
   }
}
