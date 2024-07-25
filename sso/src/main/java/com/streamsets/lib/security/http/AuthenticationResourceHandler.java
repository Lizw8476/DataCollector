package com.streamsets.lib.security.http;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.NewCookie;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

public class AuthenticationResourceHandler {
   static final Map AUTHENTICATION_OK = ImmutableMap.of("message", "Authentication succeeded");
   static final Map AUTHENTICATION_FAILED = ImmutableMap.of("message", "Authentication failed");
   private final Authentication authentication;
   private final boolean secureLoadBalancer;

   public AuthenticationResourceHandler(Authentication authentication, boolean secureLoadBalancer) {
      this.authentication = authentication;
      this.secureLoadBalancer = secureLoadBalancer;
   }

   @VisibleForTesting
   long getTimeNow() {
      return System.currentTimeMillis();
   }

   NewCookie createLoginCookie(HttpServletRequest req, SSOPrincipal principal) {
      String token = principal.getTokenStr();
      int expires = principal.getExpires() <= -1L ? -1 : (int)((principal.getExpires() - this.getTimeNow()) / 1000L);
      NewCookie authCookie = new NewCookie(HttpUtils.getLoginCookieName(), token, "/", null, null, expires, req.isSecure() || this.secureLoadBalancer);
      return authCookie;
   }

   public Response login(HttpServletRequest req, LoginJson login) {
      Utils.checkNotNull(login, "login");
      SSOPrincipal principal = this.authentication.validateUserCredentials(login.getUserName(), login.getPassword(), SSOPrincipalUtils.getClientIpAddress(req));
      Response response;
      if (principal == null) {
         response = Response.status(Status.FORBIDDEN).entity(AUTHENTICATION_FAILED).build();
      } else {
         String token = principal.getTokenStr();
         response = Response.ok().header("X-SS-User-Auth-Token", token).entity(AUTHENTICATION_OK).cookie(new NewCookie[]{this.createLoginCookie(req, principal)}).build();
         this.authentication.registerSession(principal);
      }

      return response;
   }
}
