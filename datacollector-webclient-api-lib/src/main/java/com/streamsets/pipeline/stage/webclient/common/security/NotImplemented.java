package com.streamsets.pipeline.stage.webclient.common.security;

public class NotImplemented implements WebClientCredentials {
   public WebClientCredentials.Type getType() {
      throw new UnsupportedOperationException("Authentication method not implemented");
   }
}
