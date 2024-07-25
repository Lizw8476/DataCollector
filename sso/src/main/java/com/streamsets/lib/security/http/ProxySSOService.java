package com.streamsets.lib.security.http;

import com.streamsets.datacollector.util.Configuration;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class ProxySSOService implements SSOService {
   private SSOService ssoService;

   public ProxySSOService(SSOService ssoService) {
      this.ssoService = ssoService;
   }

   public void setDelegateTo(SSOService ssoService) {
      this.ssoService = ssoService;
   }

   public SSOService getDelegateTo() {
      return this.ssoService;
   }

   public void setConfiguration(Configuration configuration) {
      this.ssoService.setConfiguration(configuration);
   }

   public void register(Map attributes) {
      this.ssoService.register(attributes);
   }

   public String createRedirectToLoginUrl(String requestUrl, boolean duplicateRedirect, HttpServletRequest req, HttpServletResponse res) {
      return this.ssoService.createRedirectToLoginUrl(requestUrl, duplicateRedirect, req, res);
   }

   public String getLoginPageUrl() {
      return this.ssoService.getLoginPageUrl();
   }

   public String getLogoutUrl() {
      return this.ssoService.getLogoutUrl();
   }

   public boolean invalidateUserToken(String authToken) {
      return this.ssoService.invalidateUserToken(authToken);
   }

   public SSOPrincipal validateUserToken(String authToken) {
      return this.ssoService.validateUserToken(authToken);
   }

   public SSOPrincipal validateAppToken(String authToken, String componentId) {
      return this.ssoService.validateAppToken(authToken, componentId);
   }

   public boolean invalidateAppToken(String authToken) {
      return this.ssoService.invalidateAppToken(authToken);
   }

   public void clearCaches() {
      this.ssoService.clearCaches();
   }

   public void setRegistrationResponseDelegate(RegistrationResponseDelegate delegate) {
      this.ssoService.setRegistrationResponseDelegate(delegate);
   }
}
