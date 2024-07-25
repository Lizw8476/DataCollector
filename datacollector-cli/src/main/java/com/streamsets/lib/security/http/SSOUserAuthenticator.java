package com.streamsets.lib.security.http;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang.StringUtils;
import org.eclipse.jetty.security.ServerAuthException;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SSOUserAuthenticator extends AbstractSSOAuthenticator {
   private static final Logger LOG = LoggerFactory.getLogger(SSOUserAuthenticator.class);
   private static final Set TOKEN_PARAM_SET = ImmutableSet.of("ss-userAuthToken", "ss-repeated-redirect");
   public static final String HTTP_META_REDIRECT_TO_SSO = "http.meta.redirect.to.sso";
   private static final String BASE_HTTP_URL_ATTR = "%s.base.http.url";
   private Configuration conf;
   private boolean doMetaRedirectToSso;
   private String dpmBaseUrl;
   private final boolean isDataCollector;
   private String engineBaseHttpUrl;
   @VisibleForTesting
   static final String HTML_META_REDIRECT = "<HTML><HEAD><meta http-equiv=\"refresh\" content=\"0; url='%s'\"/></HEAD></HTML>";

   public SSOUserAuthenticator(SSOService ssoService, @NotNull Configuration conf) {
      this(ssoService, conf, null);
   }

   public SSOUserAuthenticator(SSOService ssoService, @NotNull Configuration conf, String productName) {
      super(ssoService);
      this.conf = conf;
      this.dpmBaseUrl = conf.get("dpm.base.url", null);
      this.isDataCollector = !conf.hasName("dpm.app.security.url");
      this.doMetaRedirectToSso = conf.get("http.meta.redirect.to.sso", false);
      if (StringUtils.isNotEmpty(this.dpmBaseUrl) && this.dpmBaseUrl.endsWith("/")) {
         this.dpmBaseUrl = this.dpmBaseUrl.substring(0, this.dpmBaseUrl.length() - 1);
      }

      if (this.isDataCollector) {
         this.engineBaseHttpUrl = conf.get(String.format("%s.base.http.url", productName), null);
      }

   }

   protected Logger getLog() {
      return LOG;
   }

   StringBuffer getRequestUrl(HttpServletRequest request, Set queryStringParamsToRemove) {
      StringBuffer requestUrl;
      if (this.dpmBaseUrl != null && !this.isDataCollector) {
         requestUrl = new StringBuffer(this.dpmBaseUrl);
         requestUrl.append(request.getRequestURI());
      } else if (this.engineBaseHttpUrl != null && this.isDataCollector) {
         requestUrl = new StringBuffer(this.engineBaseHttpUrl);
      } else {
         requestUrl = new StringBuffer(request.getRequestURL());
      }

      String qs = request.getQueryString();
      if (qs != null) {
         String qsSeparator = "?";
         Iterator var6 = Splitter.on("&").split(qs).iterator();

         while(var6.hasNext()) {
            String paramArg = (String)var6.next();
            String[] paramArgArr = paramArg.split("=", 2);
            if (!queryStringParamsToRemove.contains(paramArgArr[0])) {
               requestUrl.append(qsSeparator).append(paramArg);
               qsSeparator = "&";
            }
         }
      }

      return requestUrl;
   }

   String getRequestUrl(HttpServletRequest request) {
      return this.getRequestUrl(request, Collections.emptySet()).toString();
   }

   String getRequestUrlWithoutToken(HttpServletRequest request) {
      return this.getRequestUrl(request, TOKEN_PARAM_SET).toString();
   }

   String getLoginUrl(HttpServletRequest request, boolean repeatedRedirect, HttpServletRequest httpReq, HttpServletResponse httpRes) {
      String requestUrl = this.getRequestUrl(request, TOKEN_PARAM_SET).toString();
      return this.getSsoService().createRedirectToLoginUrl(requestUrl, repeatedRedirect, httpReq, httpRes);
   }

   org.eclipse.jetty.server.Authentication redirectToSelf(HttpServletRequest httpReq, HttpServletResponse httpRes) throws ServerAuthException {
      String authToken = httpReq.getParameter("ss-userAuthToken");
      String urlWithoutToken = this.getRequestUrlWithoutToken(httpReq);
      httpRes.setHeader("X-SS-User-Auth-Token", authToken);

      try {
         LOG.debug((String)"Redirecting to self without token '{}'", (Object)urlWithoutToken);
         httpRes.sendRedirect(urlWithoutToken);
         return org.eclipse.jetty.server.Authentication.SEND_CONTINUE;
      } catch (IOException var6) {
         throw new ServerAuthException(Utils.format("Could not redirect to '{}': {}", urlWithoutToken, var6.toString(), var6));
      }
   }

   org.eclipse.jetty.server.Authentication redirectToLogin(HttpServletRequest httpReq, HttpServletResponse httpRes) throws ServerAuthException {
      boolean repeatedRedirect = httpReq.getParameter("ss-repeated-redirect") != null;
      String urlToLogin = this.getLoginUrl(httpReq, repeatedRedirect, httpReq, httpRes);

      try {
         LOG.debug((String)"Redirecting to login '{}'", (Object)urlToLogin);
         if (this.doMetaRedirectToSso) {
            httpRes.setContentType("text/html");
            httpRes.setStatus(200);
            httpRes.getWriter().println(String.format("<HTML><HEAD><meta http-equiv=\"refresh\" content=\"0; url='%s'\"/></HEAD></HTML>", urlToLogin));
         } else {
            httpRes.sendRedirect(urlToLogin);
         }

         return org.eclipse.jetty.server.Authentication.SEND_CONTINUE;
      } catch (IOException var6) {
         throw new ServerAuthException(Utils.format("Could not redirect to '{}': {}", urlToLogin, var6.toString(), var6));
      }
   }

   org.eclipse.jetty.server.Authentication redirectToLogout(HttpServletResponse httpRes) throws ServerAuthException {
      String urlToLogout = this.getSsoService().getLogoutUrl();

      try {
         LOG.debug((String)"Redirecting to logout '{}'", (Object)urlToLogout);
         httpRes.sendRedirect(urlToLogout);
         return org.eclipse.jetty.server.Authentication.SEND_SUCCESS;
      } catch (IOException var4) {
         throw new ServerAuthException(Utils.format("Could not redirect to '{}': {}", urlToLogout, var4.toString(), var4));
      }
   }

   public org.eclipse.jetty.server.Authentication returnUnauthorized(HttpServletRequest httpReq, HttpServletResponse httpRes, String principalId, String logMessageTemplate) throws ServerAuthException {
      httpRes.addCookie(this.createAuthCookie(httpReq, "", 0L));
      org.eclipse.jetty.server.Authentication ret;
      if (httpReq.getHeader("X-Requested-By") != null) {
         ret = super.returnUnauthorized(httpReq, httpRes, null, logMessageTemplate);
      } else {
         this.redirectToLogin(httpReq, httpRes);
         ret = org.eclipse.jetty.server.Authentication.SEND_FAILURE;
      }

      return ret;
   }

   Cookie createAuthCookie(HttpServletRequest httpReq, String authToken, long expiresMillis) {
      Cookie authCookie = new Cookie(this.getAuthCookieName(httpReq), authToken);
      authCookie.setPath("/");
      if (expiresMillis > 0L) {
         int secondsToLive = (int)((expiresMillis - System.currentTimeMillis()) / 1000L);
         authCookie.setMaxAge(secondsToLive);
      } else if (expiresMillis == 0L) {
         authCookie.setMaxAge(0);
      }

      if (this.isDataCollector) {
         authCookie.setSecure(httpReq.isSecure());
      } else {
         authCookie.setSecure(this.dpmBaseUrl.startsWith("https"));
      }

      return authCookie;
   }

   void setAuthCookieIfNecessary(HttpServletRequest req, HttpServletResponse res, String authToken, long expiresMillis) {
      if (!authToken.equals(this.getAuthTokenFromCookie(req))) {
         res.addCookie(this.createAuthCookie(req, authToken, expiresMillis));
      }

   }

   boolean isLogoutRequest(HttpServletRequest httpReq) {
      String logoutPath = httpReq.getContextPath() + "/logout";
      return httpReq.getMethod().equals("GET") && httpReq.getRequestURI().equals(logoutPath);
   }

   private boolean isCORSOptionsRequest(HttpServletRequest httpReq) {
      return "OPTIONS".equals(httpReq.getMethod());
   }

   String getAuthCookieName(HttpServletRequest httpReq) {
      return "SS-SSO-SESSION";
   }

   Cookie getAuthCookie(HttpServletRequest httpReq) {
      Cookie[] cookies = httpReq.getCookies();
      if (cookies != null) {
         Cookie[] var3 = cookies;
         int var4 = cookies.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            Cookie cookie = var3[var5];
            if (cookie.getName().equals(this.getAuthCookieName(httpReq))) {
               return cookie;
            }
         }
      }

      return null;
   }

   String getAuthTokenFromCookie(HttpServletRequest httpReq) {
      Cookie cookie = this.getAuthCookie(httpReq);
      return cookie == null ? null : cookie.getValue();
   }

   boolean isAuthTokenInQueryString(HttpServletRequest httpReq) {
      return httpReq.getParameter("ss-userAuthToken") != null;
   }

   String getAuthTokenFromRequest(HttpServletRequest httpReq) {
      String authToken = httpReq.getParameter("ss-userAuthToken");
      if (authToken == null) {
         authToken = httpReq.getHeader("X-SS-User-Auth-Token");
         if (authToken == null) {
            authToken = this.getAuthTokenFromCookie(httpReq);
         }
      }

      return authToken;
   }

   public org.eclipse.jetty.server.Authentication validateRequest(ServletRequest request, ServletResponse response, boolean mandatory) throws ServerAuthException {
      HttpServletRequest httpReq = (HttpServletRequest)request;
      HttpServletResponse httpRes = (HttpServletResponse)response;
      String authToken = this.getAuthTokenFromRequest(httpReq);
      org.eclipse.jetty.server.Authentication ret = null;
      if (LOG.isTraceEnabled()) {
         LOG.trace((String)"Request: {}", (Object)this.getRequestInfoForLogging(httpReq, SSOUtils.tokenForLog(authToken)));
      }

      if (this.isCORSOptionsRequest(httpReq)) {
         httpRes.setStatus(200);
         httpRes.setHeader("Access-Control-Allow-Origin", this.conf.get("http.access.control.allow.origin", "*"));
         httpRes.setHeader("Access-Control-Allow-Headers", this.conf.get("http.access.control.allow.headers", "origin, content-type, cache-control, accept, authorization, x-requested-by, x-ss-user-auth-token, x-ss-rest-call"));
         httpRes.setHeader("Access-Control-Allow-Methods", this.conf.get("http.access.control.allow.methods", "GET, POST, PUT, DELETE, OPTIONS, HEAD"));
         return org.eclipse.jetty.server.Authentication.SEND_SUCCESS;
      } else {
         if (!mandatory) {
            ret = org.eclipse.jetty.server.Authentication.NOT_CHECKED;
         } else if (authToken != null) {
            try {
               SSOPrincipal principal = this.getSsoService().validateUserToken(authToken);
               if (principal != null) {
                  SSOAuthenticationUser user = new SSOAuthenticationUser(principal);
                  if (this.isLogoutRequest(httpReq)) {
                     if (LOG.isTraceEnabled()) {
                        LOG.trace((String)"Principal '{}' Logout", (Object)principal.getPrincipalId());
                     }

                     this.getSsoService().invalidateUserToken(authToken);
                     ret = this.redirectToLogout(httpRes);
                  } else {
                     this.setAuthCookieIfNecessary(httpReq, httpRes, authToken, user.getSSOUserPrincipal().getExpires());
                     if (this.isAuthTokenInQueryString(httpReq)) {
                        if (LOG.isTraceEnabled()) {
                           LOG.trace((String)"Redirection to self, principal '{}' request: {}", (Object)principal.getPrincipalId(), (Object)this.getRequestInfoForLogging(httpReq, SSOUtils.tokenForLog(authToken)));
                        }

                        ret = this.redirectToSelf(httpReq, httpRes);
                     } else {
                        if (LOG.isDebugEnabled()) {
                           LOG.debug((String)"Principal '{}' request: {}", (Object)principal.getPrincipalId(), (Object)this.getRequestInfoForLogging(httpReq, SSOUtils.tokenForLog(authToken)));
                        }

                        ret = user;
                     }
                  }
               }
            } catch (ForbiddenException var10) {
               ret = this.returnUnauthorized(httpReq, httpRes, SSOUtils.tokenForLog(authToken), "Request: {}");
            } catch (MovedException var11) {
               ret = this.returnMoved(httpReq, httpRes, var11);
            } catch (Exception var12) {
               ret = this.returnErrorResponse(httpReq, httpRes, 500, SSOError.SSO_03.toResponse(var12.getMessage()), null, "Request: {}");
            }
         }

         if (ret == null) {
            ret = this.returnUnauthorized(httpReq, httpRes, SSOUtils.tokenForLog(authToken), "Could not authenticate: {}");
         }

         return (org.eclipse.jetty.server.Authentication)ret;
      }
   }
}
