package com.streamsets.lib.security.http;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractSSOService implements SSOService {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractSSOService.class);
   static final String TOKEN_COMPONENT_SEPARATOR = ":";
   public static final String CONFIG_PREFIX = "dpm.";
   public static final String SECURITY_SERVICE_VALIDATE_AUTH_TOKEN_FREQ_CONFIG = "dpm.security.validationTokenFrequency.secs";
   public static final String SEND_SYNC_EVENTS = "dpm.should.send.sync.events";
   public static final long SECURITY_SERVICE_VALIDATE_AUTH_TOKEN_FREQ_DEFAULT = 60L;
   public static final String DOMAIN_FOR_REQUESTED_URL_COOKIE = "dpm.domainForRequestedUrlCookie";
   public static final String USE_QUERY_STRING_FOR_REQUESTED_URL = "dpm.useQueryStringForRequestedUrl";
   public static final boolean USE_QUERY_STRING_FOR_REQUESTED_URL_DEFAULT = true;
   private String loginPageUrl;
   private String logoutUrl;
   private PrincipalCache userPrincipalCache;
   private PrincipalCache appPrincipalCache;
   private long connectionTimeout;
   private boolean useQueryStringForRequestedUrl;
   private String domainForRequestedUrlCookie;
   protected RegistrationResponseDelegate registrationResponseDelegate;
   private static final Object DUMMY = new Object();
   private ConcurrentMap lockMap = new ConcurrentHashMap();

   public void setDelegateTo(SSOService ssoService) {
      throw new UnsupportedOperationException();
   }

   public SSOService getDelegateTo() {
      throw new UnsupportedOperationException();
   }

   public void setConfiguration(Configuration conf) {
      long validateAuthTokenFrequencySecs = conf.get("dpm.security.validationTokenFrequency.secs", 60L);
      Utils.checkArgument(validateAuthTokenFrequencySecs >= 30L, Utils.format("Configuration '{}' set to '{}' seconds, it must be at least '{}' secs", new Object[]{"dpm.security.validationTokenFrequency.secs", validateAuthTokenFrequencySecs, 30}));
      this.connectionTimeout = (long)conf.get("dpm.connectionTimeout.millis", 60000);
      this.useQueryStringForRequestedUrl = conf.get("dpm.useQueryStringForRequestedUrl", true);
      this.domainForRequestedUrlCookie = conf.get("dpm.domainForRequestedUrlCookie", null);
      this.initializePrincipalCaches(TimeUnit.SECONDS.toMillis(validateAuthTokenFrequencySecs));
   }

   protected void setLoginPageUrl(String loginPageUrl) {
      this.loginPageUrl = loginPageUrl;
   }

   protected void setLogoutUrl(String logoutUrl) {
      this.logoutUrl = logoutUrl;
   }

   void initializePrincipalCaches(long ttlMillis) {
      this.userPrincipalCache = new PrincipalCache(ttlMillis, TimeUnit.HOURS.toMillis(1L));
      this.appPrincipalCache = new PrincipalCache(ttlMillis, ttlMillis);
   }

   protected PrincipalCache getUserPrincipalCache() {
      return this.userPrincipalCache;
   }

   protected PrincipalCache getAppPrincipalCache() {
      return this.appPrincipalCache;
   }

   @VisibleForTesting
   String getRequestedFullPath(String requestUrl) {
      try {
         URL url = new URL(requestUrl);
         String requestFullPath = url.getPath();
         if (url.getQuery() != null) {
            requestFullPath = requestFullPath + "?" + url.getQuery();
         }

         if (url.getRef() != null) {
            requestFullPath = requestFullPath + "#" + url.getRef();
         }

         return requestFullPath.isEmpty() ? "/" : requestFullPath;
      } catch (MalformedURLException var4) {
         throw new RuntimeException(Utils.format("Should not happen: {}", new Object[]{var4.toString()}), var4);
      }
   }

   @VisibleForTesting
   String createRedirectToLoginUrlInCookie(String requestUrl, boolean repeatedRedirect, HttpServletRequest req, HttpServletResponse res) {
      try {
         requestUrl = this.getRequestedFullPath(requestUrl);
         Cookie cookie = new Cookie("SS-SSO-REQUESTED-URL", URLEncoder.encode(requestUrl, "UTF-8"));
         cookie.setMaxAge(60);
         cookie.setPath("/");
         if (this.domainForRequestedUrlCookie != null) {
            cookie.setDomain(this.domainForRequestedUrlCookie);
         }

         res.addCookie(cookie);
         String loginUrl = this.getLoginPageUrl();
         if (repeatedRedirect) {
            loginUrl = loginUrl + "?ss-repeated-redirect=";
         }

         return loginUrl;
      } catch (UnsupportedEncodingException var7) {
         throw new RuntimeException(Utils.format("Should not happen: {}", new Object[]{var7.toString()}), var7);
      }
   }

   @VisibleForTesting
   String createRedirectToLoginUrlInQueryString(String requestUrl, boolean repeatedRedirect, HttpServletRequest req, HttpServletResponse res) {
      try {
         String url = this.loginPageUrl + "?" + "ss-requestedUrl" + "=" + URLEncoder.encode(requestUrl, "UTF-8");
         if (repeatedRedirect) {
            url = url + "&" + "ss-repeated-redirect" + "=";
         }

         return url;
      } catch (UnsupportedEncodingException var6) {
         throw new RuntimeException(Utils.format("Should not happen: {}", new Object[]{var6.toString()}), var6);
      }
   }

   public String createRedirectToLoginUrl(String requestUrl, boolean duplicateRedirect, HttpServletRequest req, HttpServletResponse res) {
      return this.useQueryStringForRequestedUrl ? this.createRedirectToLoginUrlInQueryString(requestUrl, duplicateRedirect, req, res) : this.createRedirectToLoginUrlInCookie(requestUrl, duplicateRedirect, req, res);
   }

   public String getLoginPageUrl() {
      return this.loginPageUrl;
   }

   public String getLogoutUrl() {
      return this.logoutUrl;
   }

   public SSOPrincipal validateUserToken(String authToken) {
      return this.validate(this.userPrincipalCache, this.createUserRemoteValidation(authToken), authToken, "-", "User");
   }

   public boolean invalidateUserToken(String authToken) {
      return this.userPrincipalCache.invalidate(authToken);
   }

   protected abstract SSOPrincipal validateUserTokenWithSecurityService(String var1);

   public SSOPrincipal validateAppToken(String authToken, String componentId) {
      SSOPrincipal principal = this.validate(this.appPrincipalCache, this.createAppRemoteValidation(authToken, componentId), authToken, componentId, "App");
      return principal;
   }

   public boolean invalidateAppToken(String authToken) {
      return this.appPrincipalCache.invalidate(authToken);
   }

   public void clearCaches() {
      this.getUserPrincipalCache().clear();
      this.getAppPrincipalCache().clear();
      LOG.info("Flushed user and application principal caches");
   }

   public void setRegistrationResponseDelegate(RegistrationResponseDelegate delegate) {
      this.registrationResponseDelegate = delegate;
   }

   protected abstract SSOPrincipal validateAppTokenWithSecurityService(String var1, String var2);

   @VisibleForTesting
   ConcurrentMap getLockMap() {
      return this.lockMap;
   }

   private void trace(String message, String token, String... params) {
      if (LOG.isTraceEnabled()) {
         LOG.trace(message, SSOUtils.tokenForLog(token), params);
      }

   }

   SSOPrincipal validate(PrincipalCache cache, Callable remoteValidation, String token, String componentId, String type) {
      String componentTokenCacheKey = getComponentTokenKeyForCache(token, componentId);
      SSOPrincipal principal = cache.get(componentTokenCacheKey);
      String tokenForLog = SSOUtils.tokenForLog(token);
      if (principal == null) {
         if (cache.isInvalid(componentTokenCacheKey)) {
            LOG.debug("Token '{}' invalid '{}' for component '{}'", new Object[]{type, tokenForLog, componentId});
         } else {
            this.trace("Trying to get lock for token '{}' component '{}'", tokenForLog, componentId);
            long start = System.currentTimeMillis();
            int counter = 0;

            while(this.getLockMap().putIfAbsent(componentTokenCacheKey, DUMMY) != null) {
               ++counter;
               if (counter % 1000 == 0) {
                  this.trace("Retrying getting lock for token '{}' component '{}'", tokenForLog, componentId);
               }

               ++counter;
               if (System.currentTimeMillis() - start > this.connectionTimeout + 1000L) {
                  String msg = Utils.format("Exceeded '{}' millis max wait time trying to validate component '{}'", new Object[]{this.connectionTimeout, componentId});
                  LOG.warn(msg);
                  throw new RuntimeException(msg);
               }

               try {
                  Thread.sleep(10L);
               } catch (InterruptedException var19) {
                  LOG.warn("Got interrupted while waiting for lock for token '{}' for component '{}'", tokenForLog, componentId);
                  return null;
               }
            }

            this.trace("Got lock for token '{}' component '{}'", tokenForLog, componentId);

            try {
               principal = cache.get(componentTokenCacheKey);
               if (principal == null) {
                  LOG.debug("Token '{}' component '{}' not found in cache", tokenForLog, componentId);
                  principal = (SSOPrincipal)remoteValidation.call();
                  this.trace("Adding token '{}' for component '{}' to cache", tokenForLog, componentId);
                  cache.put(componentTokenCacheKey, principal);
               } else {
                  LOG.debug("Token '{}' component '{}' found in cache", tokenForLog, componentId);
               }
            } catch (ForbiddenException var20) {
               cache.invalidate(componentTokenCacheKey);
               this.trace("ForbiddenToken '{}' invalid '{}', invalidating in cache", tokenForLog, componentId);
               throw var20;
            } catch (MovedException var21) {
               throw var21;
            } catch (Exception var22) {
               LOG.error("Exception while doing remote validation for token '{}' component '{}': {}", new Object[]{tokenForLog, componentId, var22.toString()});
               if (var22 instanceof RuntimeException) {
                  throw (RuntimeException)var22;
               }

               throw new RuntimeException(var22);
            } finally {
               this.trace("Released lock for token '{}' component '{}'", tokenForLog, componentId);
               this.getLockMap().remove(componentTokenCacheKey);
            }
         }
      }

      return principal;
   }

   Callable createUserRemoteValidation(final String authToken) {
      return new Callable() {
         public SSOPrincipal call() throws Exception {
            return AbstractSSOService.this.validateUserTokenWithSecurityService(authToken);
         }
      };
   }

   Callable createAppRemoteValidation(final String authToken, final String componentId) {
      return new Callable() {
         public SSOPrincipal call() throws Exception {
            return AbstractSSOService.this.validateAppTokenWithSecurityService(authToken, componentId);
         }
      };
   }

   private static String getComponentTokenKeyForCache(String authToken, String componentId) {
      return authToken + ":" + componentId;
   }
}
