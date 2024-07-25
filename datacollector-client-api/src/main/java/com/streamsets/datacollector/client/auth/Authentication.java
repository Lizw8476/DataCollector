package com.streamsets.datacollector.client.auth;

import java.util.Map;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;

public interface Authentication {
   void setUsername(String var1);

   void setPassword(String var1);

   void setDPMBaseURL(String var1);

   void setFilter(WebTarget var1);

   void setHeader(Invocation.Builder var1, String var2);

   void setAuthHeader(String var1, String var2);

   Map getAuthHeaders();

   String login();

   void logout(String var1);
}
