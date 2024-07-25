package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TrustStoreTypeValues implements Label {
   JKS("Java Keystore (.jks file)", "JKS"),
   PKCS12("PKCS-12 (.p12 file)", "PKCS12");

   private final String label;
   private final String name;

   private TrustStoreTypeValues(String label, String name) {
      this.label = label;
      this.name = name;
   }

   public String getLabel() {
      return this.label;
   }

   public String getName() {
      return this.name;
   }

   // $FF: synthetic method
   private static TrustStoreTypeValues[] $values() {
      return new TrustStoreTypeValues[]{JKS, PKCS12};
   }
}
