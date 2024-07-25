package com.streamsets.pipeline.stage.webclient.common.pagination.endpoint;

import java.util.Optional;

public class WebClientSingleEndpointProvider implements WebClientEndpointProvider {
   private final String url;

   public WebClientSingleEndpointProvider(String url) {
      this.url = url;
   }

   public Optional get() {
      return Optional.of(this.url);
   }

   public Optional poll() {
      return this.get();
   }

   public void add(String endpoint) {
   }
}
