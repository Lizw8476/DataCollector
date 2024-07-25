package com.streamsets.datacollector.client.auth;

import java.util.HashMap;
import java.util.Map;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;

public class HttpDPMAppAuth implements Authentication {
   private final Map authHeaders = new HashMap();

   public void setUsername(String username) {
      throw new UnsupportedOperationException();
   }

   public void setPassword(String password) {
      throw new UnsupportedOperationException();
   }

   public void setDPMBaseURL(String dpmBaseURL) {
      throw new UnsupportedOperationException();
   }

   public void setFilter(WebTarget webTarget) {
   }

   public void setHeader(Invocation.Builder builder, String userAuthToken) {
   }

   public void setAuthHeader(String headerName, String headerValue) {
      this.authHeaders.put(headerName, headerValue);
   }

   public Map getAuthHeaders() {
      return new HashMap(this.authHeaders);
   }

   public String login() {
      return null;
   }

   public void logout(String userAuthToken) {
   }
}
