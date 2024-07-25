package com.streamsets.lib.security.http;

import com.streamsets.datacollector.util.Configuration;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import org.eclipse.jetty.security.Authenticator;
import org.eclipse.jetty.security.ServerAuthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SSOAuthenticator extends AbstractSSOAuthenticator {
   private static final Logger LOG = LoggerFactory.getLogger(SSOAuthenticator.class);
   private final SSOUserAuthenticator userAuthenticator;
   private final SSOAppAuthenticator appAuthenticator;

   public SSOAuthenticator(String appContext, SSOService ssoService, Configuration configuration, String productName) {
      super(ssoService);
      this.userAuthenticator = new SSOUserAuthenticator(this.getSsoService(), configuration, productName);
      this.appAuthenticator = new SSOAppAuthenticator(this.getSsoService());
   }

   protected Logger getLog() {
      return LOG;
   }

   org.eclipse.jetty.server.Authentication validateRequestDelegation(ServletRequest request, ServletResponse response, boolean mandatory) throws ServerAuthException {
      Authenticator auth = this.userAuthenticator;
      HttpServletRequest httpReq = (HttpServletRequest)request;
      boolean isRestCall = httpReq.getHeader("X-Requested-By") != null;
      boolean isAppCall = httpReq.getHeader("X-SS-App-Auth-Token") != null || httpReq.getHeader("X-SS-App-Component-Id") != null;
      if (isAppCall && isRestCall) {
         auth = this.appAuthenticator;
         if (this.getLog().isTraceEnabled()) {
            this.getLog().trace((String)"App request '{}'", (Object)this.getRequestInfoForLogging(httpReq, "?"));
         }
      } else if (this.getLog().isTraceEnabled()) {
         this.getLog().trace((String)"User request '{}'", (Object)this.getRequestInfoForLogging(httpReq, "?"));
      }

      return ((Authenticator)auth).validateRequest(request, response, mandatory);
   }

   public org.eclipse.jetty.server.Authentication validateRequest(ServletRequest request, ServletResponse response, boolean mandatory) throws ServerAuthException {
      SSOPrincipalJson.resetRequestIpAddress();
      org.eclipse.jetty.server.Authentication authentication = this.validateRequestDelegation(request, response, mandatory);
      if (authentication instanceof SSOAuthenticationUser) {
         SSOPrincipalUtils.setRequestInfo(((SSOAuthenticationUser)authentication).getSSOUserPrincipal(), request);
      }

      return authentication;
   }
}
