package com.streamsets.pipeline.lib.config;

import java.io.IOException;
import javax.ws.rs.client.ClientRequestContext;
import javax.ws.rs.client.ClientRequestFilter;

public class SchCsrfProtectionFilter implements ClientRequestFilter {
   public static final String HEADER_NAME = "X-Requested-By";
   private final String requestedBy;

   public SchCsrfProtectionFilter(String requestedBy) {
      this.requestedBy = requestedBy;
   }

   public void filter(ClientRequestContext rc) throws IOException {
      rc.getHeaders().add("X-Requested-By", this.requestedBy);
   }
}
