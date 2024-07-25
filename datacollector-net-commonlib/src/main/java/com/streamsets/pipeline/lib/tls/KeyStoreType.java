package com.streamsets.pipeline.lib.tls;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KeyStoreType implements Label {
   JKS("Java Keystore file (JKS)", "JKS"),
   PKCS12("PKCS-12 (p12 file)", "PKCS12");

   private final String label;
   private final String javaValue;

   private KeyStoreType(String label, String javaValue) {
      this.label = label;
      this.javaValue = javaValue;
   }

   public String getLabel() {
      return this.label;
   }

   public String getJavaValue() {
      return this.javaValue;
   }

   // $FF: synthetic method
   private static KeyStoreType[] $values() {
      return new KeyStoreType[]{JKS, PKCS12};
   }
}
