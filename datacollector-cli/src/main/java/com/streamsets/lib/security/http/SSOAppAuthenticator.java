package com.streamsets.lib.security.http;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.security.ServerAuthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SSOAppAuthenticator extends AbstractSSOAuthenticator {
   private static final Logger LOG = LoggerFactory.getLogger(SSOAppAuthenticator.class);

   public SSOAppAuthenticator(SSOService ssoService) {
      super(ssoService);
   }

   protected Logger getLog() {
      return LOG;
   }

   String getAppAuthToken(HttpServletRequest req) {
      return req.getHeader("X-SS-App-Auth-Token");
   }

   String getAppComponentId(HttpServletRequest req) {
      return req.getHeader("X-SS-App-Component-Id");
   }

   public org.eclipse.jetty.server.Authentication validateRequest(ServletRequest request, ServletResponse response, boolean mandatory) throws ServerAuthException {
      HttpServletRequest httpReq = (HttpServletRequest)request;
      HttpServletResponse httpRes = (HttpServletResponse)response;
      String componentId = this.getAppComponentId(httpReq);
      Object ret;
      if (!mandatory) {
         if (LOG.isDebugEnabled()) {
            LOG.trace((String)"URL '{}' does not require authentication", (Object)this.getRequestInfoForLogging(httpReq, componentId));
         }

         ret = org.eclipse.jetty.server.Authentication.NOT_CHECKED;
      } else if (((HttpServletRequest)request).getHeader("X-Requested-By") == null) {
         ret = this.returnUnauthorized(httpReq, httpRes, componentId, "Not a REST call: {}");
      } else {
         String authToken = this.getAppAuthToken(httpReq);
         if (authToken == null) {
            ret = this.returnUnauthorized(httpReq, httpRes, componentId, "Missing app authentication token: {}");
         } else if (componentId == null) {
            ret = this.returnUnauthorized(httpReq, httpRes, null, "Missing component ID: {}");
         } else {
            try {
               SSOPrincipal principal = this.getSsoService().validateAppToken(authToken, componentId);
               if (principal != null) {
                  ret = new SSOAuthenticationUser(principal);
               } else {
                  ret = this.returnUnauthorized(httpReq, httpRes, componentId, "Invalid app authentication token: {}");
               }
            } catch (ForbiddenException var10) {
               ret = this.returnErrorResponse(httpReq, httpRes, 401, var10.getErrorInfo(), componentId, "Request: {}");
            } catch (MovedException var11) {
               ret = this.returnMoved(httpReq, httpRes, var11);
            } catch (Exception var12) {
               ret = this.returnErrorResponse(httpReq, httpRes, 500, SSOError.SSO_02.toResponse(componentId, var12.getMessage()), componentId, "Request: {}");
            }
         }
      }

      return (org.eclipse.jetty.server.Authentication)ret;
   }
}
