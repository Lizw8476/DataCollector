package com.streamsets.datacollector.client.auth;

import java.util.Collections;
import java.util.Map;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;

public abstract class AbstractAuthentication implements Authentication {
   String username;
   String password;

   public void setUsername(String username) {
      this.username = username;
   }

   public void setPassword(String password) {
      this.password = password;
   }

   public void setDPMBaseURL(String dpmBaseURL) {
   }

   public void setFilter(WebTarget webTarget) {
   }

   public void setHeader(Invocation.Builder builder, String userAuthToken) {
   }

   public Map getAuthHeaders() {
      return Collections.emptyMap();
   }

   public String login() {
      return null;
   }

   public void logout(String userAuthToken) {
   }
}
