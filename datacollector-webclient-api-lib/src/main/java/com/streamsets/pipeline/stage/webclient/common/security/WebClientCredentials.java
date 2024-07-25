package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;

public interface WebClientCredentials {
   Type getType();

   default WebClientBasicCredentials asWebClientBasicCredentials() {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0043, new Object[]{this.getType()});
   }

   default WebClientBearerCredentials asWebClientBearerCredentials() {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0043, new Object[]{this.getType()});
   }

   default WebClientDigestCredentials asWebClientDigestCredentials() {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0043, new Object[]{this.getType()});
   }

   default WebClientOAuth1Credentials asWebClientOAuth1Credentials() {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0043, new Object[]{this.getType()});
   }

   default WebClientOAuth2Credentials asWebClientOAuth2Credentials() {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0043, new Object[]{this.getType()});
   }

   public static enum Type {
      NONE,
      BASIC,
      DIGEST,
      OAUTH1,
      BEARER,
      OAUTH2;

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{NONE, BASIC, DIGEST, OAUTH1, BEARER, OAUTH2};
      }
   }
}
