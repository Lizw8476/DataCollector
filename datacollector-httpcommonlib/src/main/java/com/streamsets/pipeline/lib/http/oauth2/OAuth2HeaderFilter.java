package com.streamsets.pipeline.lib.http.oauth2;

import com.google.common.annotations.VisibleForTesting;
import java.io.IOException;
import java.util.Collections;
import javax.ws.rs.client.ClientRequestContext;
import javax.ws.rs.client.ClientRequestFilter;

public class OAuth2HeaderFilter implements ClientRequestFilter {
   public static final String BEARER = "Bearer ";
   private boolean shouldInsertHeader = true;
   @VisibleForTesting
   String authToken;

   public OAuth2HeaderFilter(String authToken) {
      this.authToken = "Bearer " + authToken;
   }

   public synchronized void filter(ClientRequestContext requestContext) throws IOException {
      if (this.shouldInsertHeader) {
         requestContext.getHeaders().put("Authorization", Collections.singletonList(this.authToken));
      }

   }

   public synchronized void setAuthToken(String newToken) {
      this.authToken = "Bearer " + newToken;
   }

   public void setShouldInsertHeader(boolean shouldInsertHeader) {
      this.shouldInsertHeader = shouldInsertHeader;
   }
}
