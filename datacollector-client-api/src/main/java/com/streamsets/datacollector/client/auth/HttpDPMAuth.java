package com.streamsets.datacollector.client.auth;

import java.util.HashMap;
import java.util.Map;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;

public class HttpDPMAuth extends AbstractAuthentication {
   private static final String X_USER_AUTH_TOKEN = "X-SS-User-Auth-Token";
   private static final String AUTHENTICATION_COOKIE_PREFIX = "SS-SSO-";
   private String dpmBaseURL;

   public void setDPMBaseURL(String dpmBaseURL) {
      if (dpmBaseURL != null && dpmBaseURL.endsWith("/")) {
         dpmBaseURL = dpmBaseURL.substring(0, dpmBaseURL.length() - 1);
      }

      this.dpmBaseURL = dpmBaseURL;
   }

   public void setHeader(Invocation.Builder builder, String tokenStr) {
      builder.header("X-SS-User-Auth-Token", tokenStr);
   }

   public void setAuthHeader(String headerName, String headerValue) {
      throw new UnsupportedOperationException("This auth doesn't support explicit addition of authentication headers");
   }

   public String login() {
      Response response = null;

      String var3;
      try {
         Map loginJson = new HashMap();
         loginJson.put("userName", this.username);
         loginJson.put("password", this.password);
         response = ((WebTarget)ClientBuilder.newClient().target(this.dpmBaseURL + "/security/public-rest/v1/authentication/login").register(new CsrfProtectionFilter("CSRF"))).request().post(Entity.json(loginJson));
         if (response.getStatus() != Response.Status.OK.getStatusCode()) {
            throw new RuntimeException("DPM Login failed, status code '" + response.getStatus() + "': " + (String)response.readEntity(String.class));
         }

         var3 = response.getHeaderString("X-SS-User-Auth-Token");
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return var3;
   }

   public void logout(String userAuthToken) {
      Response response = null;

      try {
         response = ((WebTarget)ClientBuilder.newClient().target(this.dpmBaseURL + "/security/_logout").register(new CsrfProtectionFilter("CSRF"))).request().property("jersey.config.client.followRedirects", Boolean.FALSE).header("X-SS-User-Auth-Token", userAuthToken).cookie("SS-SSO-LOGIN", userAuthToken).get();
      } finally {
         if (response != null) {
            response.close();
         }

      }

   }
}
