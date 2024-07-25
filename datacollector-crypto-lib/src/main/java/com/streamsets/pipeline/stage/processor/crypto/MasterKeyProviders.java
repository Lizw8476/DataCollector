package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MasterKeyProviders implements Label {
   AWS_KMS("Amazon AWS KMS", "AWS_KMS"),
   USER("User Supplied Key", "USER");

   private final String label;
   private final String provider;

   private MasterKeyProviders(String label, String provider) {
      this.label = label;
      this.provider = provider;
   }

   public String getLabel() {
      return this.label;
   }

   public String getProvider() {
      return this.provider;
   }

   // $FF: synthetic method
   private static MasterKeyProviders[] $values() {
      return new MasterKeyProviders[]{AWS_KMS, USER};
   }
}
