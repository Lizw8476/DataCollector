package com.streamsets.pipeline.lib.http.oauth2;

import com.streamsets.pipeline.api.Label;

public enum SigningAlgorithms implements Label {
   HS256("HMAC using SHA-256"),
   HS384("HMAC using SHA-384"),
   HS512("HMAC using SHA-512"),
   RS256("RSASSA-PKCS-v1_5 using SHA-256"),
   RS384("RSASSA-PKCS-v1_5 using SHA-384"),
   RS512("RSASSA-PKCS-v1_5 using SHA-512"),
   NONE("None");

   private final String label;

   private SigningAlgorithms(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SigningAlgorithms[] $values() {
      return new SigningAlgorithms[]{HS256, HS384, HS512, RS256, RS384, RS512, NONE};
   }
}
