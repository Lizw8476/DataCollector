package com.streamsets.pipeline.lib.http.oauth2;

import io.jsonwebtoken.SignatureAlgorithm;

public final class JWTUtils {
   private JWTUtils() {
   }

   public static SignatureAlgorithm getSignatureAlgorithm(SigningAlgorithms alg) {
      switch (alg) {
         case HS256:
            return SignatureAlgorithm.HS256;
         case HS384:
            return SignatureAlgorithm.HS384;
         case HS512:
            return SignatureAlgorithm.HS512;
         case RS256:
            return SignatureAlgorithm.RS256;
         case RS384:
            return SignatureAlgorithm.RS384;
         case RS512:
            return SignatureAlgorithm.RS512;
         case NONE:
            return SignatureAlgorithm.NONE;
         default:
            throw new IllegalStateException("Unknown Signing Algorithm: " + alg.getLabel());
      }
   }
}
