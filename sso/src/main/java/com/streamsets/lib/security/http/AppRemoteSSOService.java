package com.streamsets.lib.security.http;

import com.fasterxml.jackson.core.type.TypeReference;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.MapDifference;
import com.google.common.collect.Maps;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AppRemoteSSOService extends RemoteSSOService {
   private static final Logger LOG = LoggerFactory.getLogger(AppRemoteSSOService.class);
   private static final String COMPONENTS_FETCH_BATCH_SIZE_CONFIG = "dpm.components.fetch.batch.size";
   private static final String COMPONENTS_FETCH_INTERVAL_SECS = "dpm.components.fetch.interval.secs";
   private static final String COMPONENTS_FETCH_INITIAL_DELAY_SECS = "dpm.components.fetch.initial.delay.secs";
   public static final int DEFAULT_COMPONENTS_FETCH_BATCH_SIZE_CONFIG = 500;
   public static final int DEFAULT_COMPONENTS_FETCH_INTERVAL_SECS = 60;
   public static final int DEFAULT_COMPONENTS_FETCH_INITIAL_DELAY_SECS = 60;
   private Cache componentRedirMap;
   private Map componentPrincipalMap;
   private ScheduledExecutorService executorService;
   private RestClient.Builder principalFetcher;
   private PasswordHasher passwordHasher;
   private volatile boolean active = false;
   private String componentId;
   private int componentsFetchIntervalSecs;
   private int componentsFetchInitialDelaySecs;
   Runnable task = () -> {
      new ArrayList();

      try {
         long startTime = System.currentTimeMillis();
         RestClient.Response response = this.principalFetcher.build().get();
         long endTime = System.currentTimeMillis();
         LOG.trace("Time to get all principals: {}", (endTime - startTime) / 1000L);
         if (response.getStatus() != 200) {
            if (response.getStatus() == 403) {
               throw new ForbiddenException(response.getError());
            }

            throw new RuntimeException(Utils.format("Could not fetch principal list from security app, HTTP status '{}' message: {}", new Object[]{response.getStatus(), response.getError()}));
         }

         TypeReference<List<SSOPrincipalJson>> ssoPrincipalList = new TypeReference<List<SSOPrincipalJson>>() {
         };
         List<SSOPrincipalJson> ssoPrincipalJsons = response.getData(ssoPrincipalList);
         Map targetMap = ssoPrincipalJsons.stream().collect(Collectors.toMap((s) -> {
            return s.getPrincipalId();
         }, (s) -> {
            return s;
         }));
         MapDifference diff = Maps.difference(this.componentPrincipalMap, targetMap);
         this.componentPrincipalMap.keySet().removeAll(diff.entriesOnlyOnLeft().keySet());
         this.componentPrincipalMap.putAll(targetMap);
         if (!this.active) {
            this.active = true;
            LOG.info("Token cache is warm, and component app '{}' is ready to serve", this.componentId);
         }
      } catch (Exception var9) {
         LOG.warn("Could not fetch principal list from security app: {}", var9, var9);
      }

   };

   public void setConfiguration(Configuration conf) {
      super.setConfiguration(conf);
      if (conf.get("s4.enabled", false)) {
         this.setLoginPageUrl(conf.get("s4.asterUrl", "https://streamsets.dev:20000"));
         this.setLogoutUrl(conf.get("s4.asterUrl", "https://streamsets.dev:20000"));
      }

      String securityAppUrl = conf.get("dpm.app.security.url", null);
      if (securityAppUrl == null || securityAppUrl.isEmpty()) {
         securityAppUrl = conf.get("dpm.base.url", "http://localhost:18631");
         LOG.debug("Security App URL was NULL and has been set to dpm.base.url: {}", securityAppUrl);
      }

      securityAppUrl = getValidURL(securityAppUrl);
      String baseUrl = securityAppUrl + "security";
      int connTimeout = conf.get("dpm.connectionTimeout.millis", 60000);
      this.componentId = conf.get("dpm.componentId", null);
      String appToken = conf.get("dpm.appAuthToken", null);
      this.componentsFetchIntervalSecs = conf.get("dpm.components.fetch.interval.secs", 60);
      this.componentsFetchInitialDelaySecs = conf.get("dpm.components.fetch.initial.delay.secs", 60);
      int fetchLen = conf.get("dpm.components.fetch.batch.size", 500);
      this.principalFetcher = RestClient.builder(baseUrl).csrf(true).json(true).path("rest/v1/organizations/validComponents").timeout(connTimeout).appAuthToken(appToken).queryParam("len", String.valueOf(fetchLen)).componentId(this.componentId);
      this.executorService = Executors.newScheduledThreadPool(1);
      this.passwordHasher = new PasswordHasher(conf);
      this.componentPrincipalMap = new ConcurrentHashMap();
      this.componentRedirMap = CacheBuilder.newBuilder().expireAfterWrite(1L, TimeUnit.HOURS).build();
   }

   public boolean checkServiceActive() {
      return super.checkServiceActive();
   }

   public void register(Map attributes) {
      super.register(attributes);
      int attempts = 0;
      long delaySecs = 1L;

      while(attempts < 5) {
         if (attempts > 0) {
            delaySecs *= 2L;
            delaySecs = Math.min(delaySecs, 16L);
            LOG.warn("Warm up token cache attempt '{}', waiting for '{}' seconds before retrying ...", attempts, delaySecs);

            try {
               Thread.sleep(delaySecs * 1000L);
            } catch (InterruptedException var7) {
               String msg = "Interrupted while attempting to warm token cache";
               LOG.error(msg);
               throw new RuntimeException(msg, var7);
            }
         }

         ++attempts;

         try {
            this.task.run();
            if (this.active) {
               break;
            }
         } catch (Exception var8) {
            LOG.warn("Start up task to warm token cache failed: {}", var8);
         }
      }

      this.executorService.scheduleWithFixedDelay(this.task, (long)this.componentsFetchInitialDelaySecs, (long)this.componentsFetchIntervalSecs, TimeUnit.SECONDS);
   }

   @VisibleForTesting
   public Map getTokenMap() {
      return this.componentPrincipalMap;
   }

   @VisibleForTesting
   public PasswordHasher getPasswordHasher() {
      return this.passwordHasher;
   }

   public SSOPrincipal validateAppToken(String authToken, String componentId) {
      String movedUrl = (String)this.componentRedirMap.getIfPresent(componentId);
      if (movedUrl != null) {
         LOG.trace("Component '{}' moved to '{}', repeated attempt", componentId, movedUrl);
         throw new MovedException(movedUrl);
      } else {
         SSOPrincipalJson principalJson = (SSOPrincipalJson)this.getTokenMap().get(componentId);
         boolean verified = false;
         if (principalJson != null) {
            LOG.trace("Found principal from component principal cache for component: {}", componentId);
            String authTokehHash = (String)principalJson.getAttributes().get("authtokenhash");
            TokenInfo tokenInfo = TokenInfo.parseToken(authToken);
            verified = this.getPasswordHasher().verify(authTokehHash, tokenInfo.getSecret(), tokenInfo.getSecret());
         }

         Object principal;
         if (!verified) {
            LOG.trace("Calling remote SSO service to fetch app token for component: {}", componentId);

            try {
               principal = super.validateAppToken(authToken, componentId);
            } catch (MovedException var9) {
               LOG.trace("Component '{}' moved to '{}'", componentId, var9.getBaseUrl());
               this.componentRedirMap.put(componentId, var9.getBaseUrl());
               throw var9;
            }
         } else {
            principalJson.setTokenStr(authToken);
            principal = principalJson;
         }

         return (SSOPrincipal)principal;
      }
   }

   protected void handleMovedResponse(String newUrl) {
      throw new MovedException(newUrl);
   }
}
