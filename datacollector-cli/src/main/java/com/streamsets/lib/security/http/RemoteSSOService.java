package com.streamsets.lib.security.http;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.CharMatcher;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.RegistrationResponseJson;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoteSSOService extends AbstractSSOService {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteSSOService.class);
   public static final String DPM_BASE_URL_CONFIG = "dpm.base.url";
   public static final String DPM_APP_SECURITY_URL_CONFIG = "dpm.app.security.url";
   public static final String DPM_BASE_URL_DEFAULT = "http://localhost:18631";
   public static final String SECURITY_SERVICE_APP_AUTH_TOKEN_CONFIG = "dpm.appAuthToken";
   public static final String SECURITY_SERVICE_COMPONENT_ID_CONFIG = "dpm.componentId";
   public static final String SECURITY_SERVICE_CONNECTION_TIMEOUT_CONFIG = "dpm.connectionTimeout.millis";
   public static final String SECURITY_SERVICE_REMOTE_SSO_DISABLED_CONFIG = "dpm.remoteSso.disabled";
   public static final boolean SECURITY_SERVICE_REMOTE_SSO_DISABLED_DEFAULT = false;
   public static final String DPM_DEPLOYMENT_ID = "dpm.remote.deployment.id";
   public static final String DPM_CSP_DEPLOYMENT_ID = "dpm.remote.csp.deployment.id";
   public static final boolean DPM_USER_ALIAS_NAME_ENABLED_DEFAULT = false;
   public static final String DPM_USER_ALIAS_NAME_ENABLED = "dpm.alias.name.enabled";
   public static final int DEFAULT_SECURITY_SERVICE_CONNECTION_TIMEOUT = 60000;
   public static final String DPM_ENABLED = "dpm.enabled";
   public static final boolean DPM_ENABLED_DEFAULT = false;
   public static final String DPM_REGISTRATION_RETRY_ATTEMPTS = "registration.retry.attempts";
   public static final int DPM_REGISTRATION_RETRY_ATTEMPTS_DEFAULT = 5;
   public static final String DPM_URL_FILE = "dpm-url.txt";
   public static final int HTTP_PERMANENT_REDIRECT_STATUS = 308;
   public static final String HTTP_LOCATION_HEADER = "Location";
   private static final Map INVALID_PERMANENT_REDIR = ImmutableMap.of();
   private static final Map TOO_MANY_PERMANENT_REDIR = ImmutableMap.of();
   volatile String dpmBaseUrl;
   volatile RestClient.Builder registerClientBuilder;
   volatile RestClient.Builder userAuthClientBuilder;
   volatile RestClient.Builder appAuthClientBuilder;
   private Configuration conf;
   private String appToken;
   private String componentId;
   private volatile int connTimeout;
   private int dpmRegistrationMaxRetryAttempts;
   private volatile boolean serviceActive;

   public void setConfiguration(Configuration conf) {
      this.conf = conf;
      super.setConfiguration(conf);
      this.createLoginLogoutUrls(this.getExternalDpmBaseUrl());
      this.dpmBaseUrl = this.getDpmBaseUrl();
      this.createRestClientBuilders(this.dpmBaseUrl);
      this.componentId = conf.get("dpm.componentId", null);
      this.appToken = conf.get("dpm.appAuthToken", null);
      this.connTimeout = conf.get("dpm.connectionTimeout.millis", 60000);
      this.dpmRegistrationMaxRetryAttempts = conf.get("registration.retry.attempts", 5);
   }

   protected String getDpmBaseUrl() {
      String securityAppUrl = this.conf.get("dpm.app.security.url", null);
      if (securityAppUrl == null || securityAppUrl.isEmpty()) {
         securityAppUrl = this.getExternalDpmBaseUrl();
         LOG.debug((String)"Security App URL was NULL and has been set to dpm.base.url: {}", (Object)securityAppUrl);
      }

      return getValidURL(securityAppUrl);
   }

   protected String getExternalDpmBaseUrl() {
      return getValidURL(this.conf.get("dpm.base.url", "http://localhost:18631"));
   }

   synchronized void createLoginLogoutUrls(String externalBaseUrl) {
      String externalUrl = getValidURL(externalBaseUrl) + "security";
      this.setLoginPageUrl(externalUrl + "/login");
      this.setLogoutUrl(externalUrl + "/_logout");
   }

   @VisibleForTesting
   synchronized void createRestClientBuilders(String baseAppUrl) {
      Utils.checkArgument(baseAppUrl.toLowerCase().startsWith("http:") || baseAppUrl.toLowerCase().startsWith("https:"), Utils.formatL("Security service base URL must be HTTP/HTTPS '{}'", baseAppUrl));
      if (baseAppUrl.toLowerCase().startsWith("http://")) {
         LOG.warn((String)"Security service base URL is not secure '{}'", (Object)baseAppUrl);
      }

      this.dpmBaseUrl = getValidURL(baseAppUrl);
      String dpmSecurityUrl = this.dpmBaseUrl + "security";
      LOG.info((String)"createRestClientBuilders() - setting clientBuilders to use dpmSecurityUrl: '{}'", (Object)dpmSecurityUrl);
      if (this.registerClientBuilder == null) {
         this.registerClientBuilder = RestClient.builder(dpmSecurityUrl).csrf(true).json(true).path("public-rest/v1/components/registration").timeout(this.connTimeout);
      } else {
         this.registerClientBuilder.baseUrl(dpmSecurityUrl);
      }

      if (this.userAuthClientBuilder == null) {
         this.userAuthClientBuilder = RestClient.builder(dpmSecurityUrl).csrf(true).json(true).path("rest/v1/validateAuthToken/user").timeout(this.connTimeout);
      } else {
         this.userAuthClientBuilder.baseUrl(dpmSecurityUrl);
      }

      if (this.appAuthClientBuilder == null) {
         this.appAuthClientBuilder = RestClient.builder(dpmSecurityUrl).csrf(true).json(true).path("rest/v1/validateAuthToken/component").timeout(this.connTimeout);
      } else {
         this.appAuthClientBuilder.baseUrl(dpmSecurityUrl);
      }

   }

   @VisibleForTesting
   public RestClient.Builder getRegisterClientBuilder() {
      return this.registerClientBuilder;
   }

   @VisibleForTesting
   public RestClient.Builder getUserAuthClientBuilder() {
      return this.userAuthClientBuilder;
   }

   @VisibleForTesting
   public RestClient.Builder getAppAuthClientBuilder() {
      return this.appAuthClientBuilder;
   }

   @VisibleForTesting
   void sleep(int secs) {
      try {
         Thread.sleep((long)(secs * 1000));
      } catch (InterruptedException var4) {
         String msg = "Interrupted while attempting DPM registration";
         LOG.error(msg);
         throw new RuntimeException(msg, var4);
      }
   }

   void updateConnectionTimeout(RestClient.Response response) {
      LOG.debug("Updating connection timeout");
      String timeout = response.getHeader("X-SS-CONNECTION-TIMEOUT");
      this.connTimeout = timeout == null ? this.connTimeout : Integer.parseInt(timeout);
   }

   protected boolean checkServiceActive() {
      boolean active;
      try {
         URL url = new URL(this.getLoginPageUrl());
         HttpURLConnection httpURLConnection = (HttpURLConnection)url.openConnection();
         httpURLConnection.setConnectTimeout(this.connTimeout);
         httpURLConnection.setReadTimeout(this.connTimeout);
         int status = httpURLConnection.getResponseCode();
         active = status == 200;
         if (!active) {
            LOG.warn((String)"DPM reachable but returning '{}' HTTP status on login", (Object)status);
         }
      } catch (IOException var5) {
         LOG.warn((String)"DPM not reachable: {}", (Object)var5.toString());
         active = false;
      }

      LOG.debug((String)"DPM current status '{}'", (Object)(active ? "ACTIVE" : "NON ACTIVE"));
      return active;
   }

   public boolean isServiceActive(boolean checkNow) {
      if (checkNow) {
         this.serviceActive = this.checkServiceActive();
      }

      return this.serviceActive;
   }

   public void register(Map attributes) {
      if (!this.appToken.isEmpty() && !this.componentId.isEmpty()) {
         LOG.info((String)"Registering with DPM; componentId:{}", (Object)this.componentId);
         Map registrationData = new HashMap();
         registrationData.put("authToken", this.appToken);
         registrationData.put("componentId", this.componentId);
         registrationData.put("attributes", attributes);
         int delaySecs = 1;
         int attempts = 0;
         boolean registered = false;

         while(attempts < this.dpmRegistrationMaxRetryAttempts) {
            if (attempts > 0) {
               delaySecs *= 2;
               delaySecs = Math.min(delaySecs, 16);
               LOG.warn((String)"DPM registration attempt '{}', waiting for '{}' seconds before retrying ...", (Object)attempts, (Object)delaySecs);
               this.sleep(delaySecs);
            }

            ++attempts;

            try {
               LOG.info((String)"Attempting DPM registration, attempt: {}", (Object)attempts);
               RestClient restClient = this.getRegisterClientBuilder().build();
               RestClient.Response response = restClient.post(registrationData);
               int status = response.getStatus();
               LOG.debug("POST {}  {}  {} ---->>>>  status: {}", restClient.baseUrl, restClient.path, restClient.queryParams, status);
               if (status == 200) {
                  this.updateConnectionTimeout(response);
                  this.processRegistrationResponse(response);
                  LOG.debug("Registered with DPM");
                  registered = true;
                  break;
               }

               if (status == 503) {
                  LOG.warn("DPM Registration unavailable");
               } else {
                  if (status != 308) {
                     if (status != 403 && status != 400) {
                        LOG.warn((String)"Failed to registered to DPM, HTTP status '{}': {}", (Object)status, (Object)response.getError());
                        break;
                     }

                     throw new RuntimeException(Utils.format("Failed registration for component ID '{}': {}", this.componentId, response.getError()));
                  }

                  String newLocation = response.getHeader("Location");
                  LOG.info((String)"Received a MOVED_PERMANENTLY to '{}'", (Object)newLocation);
                  if (newLocation == null) {
                     throw new ForbiddenException(INVALID_PERMANENT_REDIR);
                  }

                  this.handleMovedResponse(newLocation);
               }
            } catch (IOException var13) {
               LOG.warn((String)"DPM Registration failed: {}", (Object)var13.toString());
            } finally {
               LOG.info((String)"DPM registration attempt: {}, DPM registration success: {}", (Object)attempts, (Object)registered);
            }
         }

         if (registered) {
            LOG.debug((String)"DPM registration success after '{}' attempts", (Object)attempts);
            this.clearCaches();
            this.serviceActive = true;
         } else {
            LOG.warn((String)"DPM registration failed after '{}' attempts", (Object)attempts);
         }

      } else {
         if (this.appToken.isEmpty()) {
            LOG.warn("Skipping component registration to DPM, application auth token is not set");
         }

         if (this.componentId.isEmpty()) {
            LOG.warn("Skipping component registration to DPM, component ID is not set");
         }

         throw new RuntimeException("Registration to DPM not done, missing component ID or app auth token");
      }
   }

   private void processRegistrationResponse(RestClient.Response response) throws IOException {
      LOG.info("Processing DPM registration response");
      if (!response.haveData()) {
         LOG.debug("Received empty registration response from Control Hub");
      } else {
         if (this.registrationResponseDelegate == null) {
            LOG.warn("Missing DPM response delegate during DPM registration");
         } else {
            RegistrationResponseJson registrationResponse = (RegistrationResponseJson)response.getData(RegistrationResponseJson.class);
            this.registrationResponseDelegate.processRegistrationResponse(registrationResponse);
         }

      }
   }

   public void setComponentId(String componentId) {
      componentId = componentId != null ? componentId.trim() : null;
      Utils.checkArgument(componentId != null && !componentId.isEmpty(), "Component ID cannot be NULL or empty");
      this.componentId = componentId;
      this.registerClientBuilder.componentId(componentId);
      this.userAuthClientBuilder.componentId(componentId);
      this.appAuthClientBuilder.componentId(componentId);
   }

   public void setApplicationAuthToken(String appToken) {
      appToken = appToken != null ? appToken.trim() : null;
      this.appToken = appToken;
      this.registerClientBuilder.appAuthToken(appToken);
      this.userAuthClientBuilder.appAuthToken(appToken);
      this.appAuthClientBuilder.appAuthToken(appToken);
   }

   private boolean checkServiceActiveIfInActive() {
      if (!this.serviceActive) {
         this.serviceActive = this.checkServiceActive();
      }

      return this.serviceActive;
   }

   protected SSOPrincipal validateUserTokenWithSecurityService(String userAuthToken) {
      return this.validateTokenWithSecurityService(() -> {
         ValidateUserAuthTokenJson authTokenJson = new ValidateUserAuthTokenJson();
         authTokenJson.setAuthToken(userAuthToken);
         RestClient restClient = this.getUserAuthClientBuilder().build();
         return restClient.post(authTokenJson);
      }, userAuthToken, "User session");
   }

   protected SSOPrincipal validateAppTokenWithSecurityService(String authToken, String componentId) {
      return this.validateTokenWithSecurityService(() -> {
         ValidateComponentAuthTokenJson authTokenJson = new ValidateComponentAuthTokenJson();
         authTokenJson.setComponentId(componentId);
         authTokenJson.setAuthToken(authToken);
         RestClient restClient = this.getAppAuthClientBuilder().build();
         return restClient.post(authTokenJson);
      }, authToken, "API token '" + componentId + "'");
   }

   protected SSOPrincipal validateTokenWithSecurityService(Callable restCall, String authToken, String forMessages) {
      Utils.checkState(this.checkServiceActiveIfInActive(), "Security service not active");
      SSOPrincipalJson principal = null;

      try {
         int tries = 2;

         do {
            RestClient.Response response = (RestClient.Response)restCall.call();
            int status = response.getStatus();
            if (status == 200) {
               this.updateConnectionTimeout(response);
               principal = (SSOPrincipalJson)response.getData(SSOPrincipalJson.class);
            } else {
               if (status == 403) {
                  throw new ForbiddenException(response.getError());
               }

               if (status != 308) {
                  throw new RuntimeException(Utils.format("Could not validate {}, HTTP status '{}' message: {}", forMessages, status, response.getError()));
               }

               String newLocation = response.getHeader("Location");
               LOG.info((String)"Received a MOVED_PERMANENTLY to '{}'", (Object)newLocation);
               if (newLocation == null) {
                  throw new ForbiddenException(INVALID_PERMANENT_REDIR);
               }

               this.handleMovedResponse(newLocation);
            }
         } while(principal == null && tries-- > 0);

         if (principal == null && tries == 0) {
            throw new ForbiddenException(TOO_MANY_PERMANENT_REDIR);
         }
      } catch (IOException var9) {
         LOG.warn((String)"Could not do {} validation, going inactive: {}", (Object)forMessages, (Object)var9.toString());
         this.serviceActive = false;
         throw new RuntimeException(Utils.format("Could not connect to security service: {}", var9), var9);
      } catch (Exception var10) {
         if (var10 instanceof RuntimeException) {
            throw (RuntimeException)var10;
         }

         throw new RuntimeException(var10);
      }

      if (principal != null) {
         principal.setTokenStr(authToken);
         principal.lock();
         LOG.debug((String)"Validated token {} for '{}'", (Object)forMessages, (Object)principal.getPrincipalId());
      }

      return principal;
   }

   protected void handleMovedResponse(String newUrl) {
      String baseUrl = getValidURL(MovedException.extractBaseUrl(newUrl));
      Utils.checkState(this.conf.get("dpm.app.security.url", null) == null, "Automatic update of dpm.base.url can only be done if dpm.app.<APP>.url configs are not defined");
      this.persistNewDpmBaseUrl(baseUrl);
      this.createLoginLogoutUrls(baseUrl);
      this.dpmBaseUrl = baseUrl;
      this.createRestClientBuilders(baseUrl);
   }

   @VisibleForTesting
   void persistNewDpmBaseUrl(String baseUrl) {
      persistNewDpmBaseUrl(this.conf.getFilRefsBaseDir(), baseUrl);
   }

   public static void persistNewDpmBaseUrl(File dir, String baseUrl) {
      baseUrl = CharMatcher.is('/').trimTrailingFrom(baseUrl);
      File dpmUrlFile = new File(dir, "dpm-url.txt");

      try {
         Writer w = new FileWriter(dpmUrlFile);

         try {
            w.write(baseUrl);
         } catch (Throwable var7) {
            try {
               w.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         w.close();
      } catch (IOException var8) {
         throw new RuntimeException(Utils.format("Could not write new DPM base URL to '{}', error: {}", dpmUrlFile, var8), var8);
      }

      LOG.info((String)"Updated DPM base URL to {}", (Object)baseUrl);
   }

   public static String getValidURL(String url) {
      if (!url.endsWith("/")) {
         url = url + "/";
      }

      return url.trim();
   }

   @VisibleForTesting
   int getConnectionTimeout() {
      return this.connTimeout;
   }

   public DpmClientInfo getDpmClientInfo() {
      return new DpmClientInfo() {
         public String getDpmBaseUrl() {
            return RemoteSSOService.this.dpmBaseUrl;
         }

         public Map getHeaders() {
            return ImmutableMap.of("X-SS-App-Component-Id".toLowerCase(), RemoteSSOService.this.componentId, "X-SS-App-Auth-Token".toLowerCase(), RemoteSSOService.this.appToken);
         }

         public void setDpmBaseUrl(String dpmBaseUrl) {
            RemoteSSOService.this.handleMovedResponse(dpmBaseUrl);
         }
      };
   }
}
