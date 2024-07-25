package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.Label;

public enum SaslMechanisms implements Label {
   GSSAPI("GSSAPI (Kerberos)", "GSSAPI"),
   PLAIN("PLAIN", "PLAIN");

   private final String label;
   private final String mechanism;

   private SaslMechanisms(String label, String mechanism) {
      this.label = label;
      this.mechanism = mechanism;
   }

   public String getLabel() {
      return this.label;
   }

   public String getMechanism() {
      return this.mechanism;
   }

   public boolean isOneOf(SaslMechanisms... mechanisms) {
      if (mechanisms == null) {
         return false;
      } else {
         SaslMechanisms[] var2 = mechanisms;
         int var3 = mechanisms.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            SaslMechanisms m = var2[var4];
            if (this == m) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static SaslMechanisms[] $values() {
      return new SaslMechanisms[]{GSSAPI, PLAIN};
   }
}
