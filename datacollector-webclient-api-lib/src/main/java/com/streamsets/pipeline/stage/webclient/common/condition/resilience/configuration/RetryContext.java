package com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class RetryContext {
   private final WebClientRealm realm;

   public RetryContext(WebClientRealm realm) {
      this.realm = realm;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public void reset() {
   }
}
