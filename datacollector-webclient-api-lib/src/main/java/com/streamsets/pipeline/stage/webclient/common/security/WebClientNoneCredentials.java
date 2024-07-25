package com.streamsets.pipeline.stage.webclient.common.security;

public class WebClientNoneCredentials implements WebClientCredentials {
   public WebClientCredentials.Type getType() {
      return WebClientCredentials.Type.NONE;
   }
}
