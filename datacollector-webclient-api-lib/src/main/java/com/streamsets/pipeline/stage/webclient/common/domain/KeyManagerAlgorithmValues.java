package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum KeyManagerAlgorithmValues implements com.streamsets.pipeline.api.Label {
   SunX509("SunX509");

   private final String label;

   private KeyManagerAlgorithmValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KeyManagerAlgorithmValues[] $values() {
      return new KeyManagerAlgorithmValues[]{SunX509};
   }

   public abstract static class Label {
      public static final String SunX509 = "SunX509";
   }
}
