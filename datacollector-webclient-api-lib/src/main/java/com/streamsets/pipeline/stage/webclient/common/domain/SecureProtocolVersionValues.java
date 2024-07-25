package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum SecureProtocolVersionValues implements com.streamsets.pipeline.api.Label {
   TLSv1_2("TLSv1.2");

   private final String label;

   private SecureProtocolVersionValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SecureProtocolVersionValues[] $values() {
      return new SecureProtocolVersionValues[]{TLSv1_2};
   }

   public abstract static class Label {
      public static final String TLSv1_2 = "TLSv1.2";
   }
}
