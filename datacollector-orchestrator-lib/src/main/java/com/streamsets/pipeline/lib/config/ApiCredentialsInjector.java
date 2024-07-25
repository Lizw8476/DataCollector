package com.streamsets.pipeline.lib.config;

import java.io.IOException;
import java.util.Map;
import javax.ws.rs.client.ClientRequestContext;
import javax.ws.rs.client.ClientRequestFilter;

public class ApiCredentialsInjector implements ClientRequestFilter {
   private final Map headers;

   public ApiCredentialsInjector(Map headers) {
      this.headers = headers;
   }

   public void filter(ClientRequestContext clientRequestContext) throws IOException {
      this.headers.forEach((k, v) -> {
         clientRequestContext.getHeaders().add(k, v);
      });
   }
}
