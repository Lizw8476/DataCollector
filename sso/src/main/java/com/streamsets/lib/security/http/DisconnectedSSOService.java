package com.streamsets.lib.security.http;

import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;

public class DisconnectedSSOService extends AbstractSSOService {
   private final DisconnectedAuthentication authentication;
   private volatile boolean enabled;

   public DisconnectedSSOService(DisconnectedAuthentication authentication) {
      this.authentication = authentication;
   }

   public void setConfiguration(Configuration conf) {
      super.setConfiguration(conf);
      this.setLoginPageUrl("/security/login");
      this.setLogoutUrl("/security/_logout");
   }

   protected SSOPrincipal validateUserTokenWithSecurityService(String authToken) throws ForbiddenException {
      Utils.checkState(this.isEnabled(), "Disconnected mode not enabled");
      SSOPrincipal principal = this.authentication.getSessionHandler().get(authToken);
      if (principal == null) {
         Map error = ImmutableMap.of("message", Utils.format("Unrecognized token '{}'", new Object[]{SSOUtils.tokenForLog(authToken)}));
         throw new ForbiddenException(error);
      } else {
         return principal;
      }
   }

   protected SSOPrincipal validateAppTokenWithSecurityService(String authToken, String componentId) throws ForbiddenException {
      throw new UnsupportedOperationException();
   }

   public void register(Map attributes) {
      this.authentication.reset();
      this.clearCaches();
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   public boolean isEnabled() {
      return this.enabled;
   }
}
