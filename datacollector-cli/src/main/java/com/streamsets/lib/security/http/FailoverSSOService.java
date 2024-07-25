package com.streamsets.lib.security.http;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.util.Configuration;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FailoverSSOService implements SSOService {
   private static final Logger LOG = LoggerFactory.getLogger(FailoverSSOService.class);
   private final RemoteSSOService remoteService;
   private final DisconnectedSSOService disconnectedService;
   private volatile SSOService activeService;
   private volatile boolean recoveryInProgress;
   private Map registrationAttributes;

   public FailoverSSOService(RemoteSSOService remoteService, DisconnectedSSOService disconnectedService) {
      this.remoteService = remoteService;
      this.disconnectedService = disconnectedService;
      this.activeService = remoteService;
   }

   @VisibleForTesting
   SSOService getActiveService() {
      return this.activeService;
   }

   @VisibleForTesting
   boolean isRecoveryInProgress() {
      return this.recoveryInProgress;
   }

   @VisibleForTesting
   void setRecoveryInProgress(boolean inProgress) {
      this.recoveryInProgress = inProgress;
   }

   public void setDelegateTo(SSOService ssoService) {
      throw new UnsupportedOperationException();
   }

   public SSOService getDelegateTo() {
      throw new UnsupportedOperationException();
   }

   public void setConfiguration(Configuration configuration) {
      this.remoteService.setConfiguration(configuration);
      this.disconnectedService.setConfiguration(configuration);
   }

   @VisibleForTesting
   void failoverIfRemoteNotActive(boolean checkNow) {
      if (this.activeService == this.remoteService && !this.remoteService.isServiceActive(checkNow)) {
         LOG.info("RemoteSSOService is not active, changing to disconnected mode");
         this.activeService = this.disconnectedService;
         this.activeService.register(this.registrationAttributes);
      }

      if (this.activeService == this.disconnectedService && !this.isRecoveryInProgress()) {
         boolean triggerRecovery = false;
         synchronized(this) {
            if (!this.isRecoveryInProgress()) {
               this.setRecoveryInProgress(true);
               triggerRecovery = true;
            }
         }

         if (triggerRecovery) {
            LOG.debug("RemoteSSOService starting a recovery attempt");
            this.runRecovery();
         }
      }

   }

   @VisibleForTesting
   Thread runRecovery() {
      Thread thread = new Thread(new Runnable() {
         public void run() {
            try {
               FailoverSSOService.this.remoteService.register(FailoverSSOService.this.registrationAttributes);
               if (FailoverSSOService.this.remoteService.isServiceActive(false)) {
                  FailoverSSOService.LOG.info("RemoteSSOService is active, changing to connected mode");
                  FailoverSSOService.this.activeService = FailoverSSOService.this.remoteService;
               } else {
                  FailoverSSOService.LOG.debug("RemoteSSOService still not active, remaining in disconnected mode");
               }
            } catch (Exception var2) {
               FailoverSSOService.LOG.error((String)"Error while trying to activate RemoteSSOService: {}", (Object)var2.toString(), (Object)var2);
            }

            FailoverSSOService.this.setRecoveryInProgress(false);
         }
      });
      thread.setDaemon(true);
      thread.setName("RemoteSSOService-recovery");
      thread.start();
      return thread;
   }

   public void register(Map attributes) {
      this.registrationAttributes = attributes;
      this.remoteService.register(attributes);
      this.failoverIfRemoteNotActive(false);
   }

   public String createRedirectToLoginUrl(String requestUrl, boolean duplicateRedirect, HttpServletRequest req, HttpServletResponse res) {
      this.failoverIfRemoteNotActive(true);
      return this.getActiveService().createRedirectToLoginUrl(requestUrl, duplicateRedirect, req, res);
   }

   public String getLoginPageUrl() {
      this.failoverIfRemoteNotActive(false);
      return this.getActiveService().getLoginPageUrl();
   }

   public String getLogoutUrl() {
      this.failoverIfRemoteNotActive(false);
      return this.getActiveService().getLogoutUrl();
   }

   public SSOPrincipal validateUserToken(String authToken) {
      this.failoverIfRemoteNotActive(false);
      return this.getActiveService().validateUserToken(authToken);
   }

   public boolean invalidateUserToken(String authToken) {
      this.failoverIfRemoteNotActive(false);
      return this.getActiveService().invalidateUserToken(authToken);
   }

   public SSOPrincipal validateAppToken(String authToken, String componentId) {
      this.failoverIfRemoteNotActive(false);
      return this.getActiveService().validateAppToken(authToken, componentId);
   }

   public boolean invalidateAppToken(String authToken) {
      this.failoverIfRemoteNotActive(false);
      return this.getActiveService().invalidateAppToken(authToken);
   }

   public void clearCaches() {
      this.failoverIfRemoteNotActive(false);
      this.getActiveService().clearCaches();
   }

   public void setRegistrationResponseDelegate(RegistrationResponseDelegate delegate) {
      this.remoteService.setRegistrationResponseDelegate(delegate);
      this.disconnectedService.setRegistrationResponseDelegate(delegate);
   }
}
