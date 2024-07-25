package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.Label;

public enum KeystoreTypes implements Label {
   JKS("JKS"),
   PKCS12("PKCS12");

   private final String label;

   private KeystoreTypes(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public String toString() {
      return this.getLabel();
   }

   // $FF: synthetic method
   private static KeystoreTypes[] $values() {
      return new KeystoreTypes[]{JKS, PKCS12};
   }
}
