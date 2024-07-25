package com.streamsets.datacollector.client.auth;

import javax.ws.rs.client.WebTarget;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;

public class HttpBasicAuth extends AbstractAuthentication {
   public void setFilter(WebTarget webTarget) {
      HttpAuthenticationFeature feature = HttpAuthenticationFeature.basic(this.username, this.password);
      webTarget.register(feature);
   }

   public void setAuthHeader(String headerName, String headerValue) {
      throw new UnsupportedOperationException("This auth doesn't support explicit addition of authentication headers");
   }
}
