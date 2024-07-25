package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SigningAlgorithmValues implements Label {
   NONE("None"),
   ES256("ECDSA using P-256 and SHA-256"),
   ES384("ECDSA using P-384 and SHA-384"),
   ES512("ECDSA using P-512 and SHA-512"),
   HS256("HMAC using SHA-256"),
   HS384("HMAC using SHA-384"),
   HS512("HMAC using SHA-512"),
   PS256("RSASSA-PSS using SHA-256 and MGF1 with SHA-256"),
   PS384("RSASSA-PSS using SHA-384 and MGF1 with SHA-384"),
   PS512("RSASSA-PSS using SHA-512 and MGF1 with SHA-512"),
   RS256("RSASSA-PKCS-v1_5 using SHA-256"),
   RS384("RSASSA-PKCS-v1_5 using SHA-384"),
   RS512("RSASSA-PKCS-v1_5 using SHA-512");

   private final String label;

   private SigningAlgorithmValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SigningAlgorithmValues[] $values() {
      return new SigningAlgorithmValues[]{NONE, ES256, ES384, ES512, HS256, HS384, HS512, PS256, PS384, PS512, RS256, RS384, RS512};
   }
}
