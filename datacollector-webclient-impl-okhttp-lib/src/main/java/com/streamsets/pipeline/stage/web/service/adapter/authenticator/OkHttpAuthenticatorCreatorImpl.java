package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientCredentials.Type;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import okhttp3.Authenticator;

public class OkHttpAuthenticatorCreatorImpl implements OkHttpAuthenticatorCreator {
   private static final Map AUTHENTICATORS;
   private final WebClientCredentials credentials;

   public OkHttpAuthenticatorCreatorImpl(WebClientCredentials credentials) {
      this.credentials = credentials;
   }

   public Authenticator create() {
      return ((OkHttpAuthenticatorCreator)((Function)AUTHENTICATORS.get(this.credentials.getType())).apply(this.credentials)).create();
   }

   @VisibleForTesting
   public static boolean checkAuthenticators() {
      Stream var10000 = Arrays.stream(Type.values());
      Map var10001 = AUTHENTICATORS;
      Objects.requireNonNull(var10001);
      if (!var10000.allMatch(var10001::containsKey)) {
         throw new IllegalStateException("Unmapped credential type found");
      } else {
         return true;
      }
   }

   static {
      AUTHENTICATORS = ImmutableMap.of(Type.NONE, (credentials) -> {
         return new OkHttpNoneAuthenticatorCreator();
      }, Type.BASIC, (credentials) -> {
         return new OkHttpBasicAuthenticatorCreator(credentials.asWebClientBasicCredentials());
      }, Type.BEARER, (credentials) -> {
         return new OkHttpBearerAuthenticatorCreator(credentials.asWebClientBearerCredentials());
      }, Type.DIGEST, (credentials) -> {
         return new OkHttpDigestAuthenticatorCreator(credentials.asWebClientDigestCredentials());
      }, Type.OAUTH1, (credentials) -> {
         return new OkHttpNoneAuthenticatorCreator();
      }, Type.OAUTH2, (credentials) -> {
         return new OkHttpNoneAuthenticatorCreator();
      });

      assert checkAuthenticators();

   }

   static class OkHttpNoneAuthenticatorCreator implements OkHttpAuthenticatorCreator {
      public Authenticator create() {
         return Authenticator.NONE;
      }
   }
}
