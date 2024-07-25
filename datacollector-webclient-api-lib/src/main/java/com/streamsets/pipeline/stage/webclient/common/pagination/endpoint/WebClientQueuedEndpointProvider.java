package com.streamsets.pipeline.stage.webclient.common.pagination.endpoint;

import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class WebClientQueuedEndpointProvider implements WebClientEndpointProvider {
   private BlockingQueue endpoints;

   public WebClientQueuedEndpointProvider(String... endpoints) {
      this.endpoints = new LinkedBlockingQueue(Arrays.asList(endpoints));
   }

   public Optional get() throws InterruptedException {
      return Optional.of((String)this.endpoints.take());
   }

   public Optional poll() {
      return this.endpoints.isEmpty() ? Optional.empty() : Optional.of((String)this.endpoints.poll());
   }

   public void add(String endpoint) throws InterruptedException {
      if (endpoint != null) {
         this.endpoints.put(endpoint);
      }

   }
}
