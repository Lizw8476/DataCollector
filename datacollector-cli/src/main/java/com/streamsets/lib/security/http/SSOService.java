package com.streamsets.lib.security.http;

import com.streamsets.datacollector.util.Configuration;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public interface SSOService {
   String SSO_SERVICE_KEY = "ssoService";

   void setDelegateTo(SSOService var1);

   SSOService getDelegateTo();

   void setConfiguration(Configuration var1);

   void register(Map var1);

   String createRedirectToLoginUrl(String var1, boolean var2, HttpServletRequest var3, HttpServletResponse var4);

   String getLoginPageUrl();

   String getLogoutUrl();

   SSOPrincipal validateUserToken(String var1);

   boolean invalidateUserToken(String var1);

   SSOPrincipal validateAppToken(String var1, String var2);

   boolean invalidateAppToken(String var1);

   void clearCaches();

   void setRegistrationResponseDelegate(RegistrationResponseDelegate var1);

   public interface Listener {
      void invalidate(List var1);
   }
}
