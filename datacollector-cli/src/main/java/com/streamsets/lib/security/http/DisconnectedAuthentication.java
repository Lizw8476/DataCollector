package com.streamsets.lib.security.http;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.util.Configuration;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DisconnectedAuthentication implements Authentication {
   private static final Logger LOG = LoggerFactory.getLogger(DisconnectedAuthentication.class);
   public static final String DISCONNECTED_MODE_ROLE = "disconnected-sso";
   private final File file;
   private DisconnectedSessionHandler sessionHandler;
   private PasswordHasher passwordHasher;
   private DisconnectedSecurityInfo info;

   public DisconnectedAuthentication(File file) {
      this.file = file;
      this.reset();
   }

   public void reset() {
      this.sessionHandler = new DisconnectedSessionHandler();
      this.passwordHasher = new PasswordHasher(new Configuration());

      try {
         if (this.file.exists()) {
            LOG.info((String)"Loaded credentials file '{}'", (Object)this.file.getAbsolutePath());
            this.info = DisconnectedSecurityInfo.fromJsonFile(this.file);
         } else {
            LOG.warn((String)"Credentials file '{}' does not exist", (Object)this.file.getAbsolutePath());
            this.info = null;
         }
      } catch (IOException var2) {
         LOG.error("Could not read disconnected security info file '{}': {}", this.file.getAbsoluteFile(), var2.toString(), var2);
         this.info = null;
      }

   }

   public SSOPrincipal validateUserCredentials(String userName, String password, String ipAddress) {
      SSOPrincipalJson principal = null;
      if (this.info != null) {
         DisconnectedSecurityInfo.Entry entry = this.info.getEntry(userName);
         if (entry != null && this.passwordHasher.verify(entry.getPasswordHash(), userName, password)) {
            principal = new SSOPrincipalJson();
            principal.setPrincipalId(userName);
            principal.setPrincipalName("-");
            principal.setEmail("-");
            principal.setOrganizationId(userName.substring(userName.indexOf("@") + 1));
            principal.setOrganizationName("-");
            Set roles = (new ImmutableSet.Builder()).addAll((Iterable)entry.getRoles()).add((Object)"disconnected-sso").build();
            principal.getRoles().addAll(roles);
            principal.getGroups().addAll(entry.getGroups() == null ? Collections.emptyList() : entry.getGroups());
            principal.setTokenStr(UUID.randomUUID().toString());
            principal.setExpires(-1L);
            principal.setRequestIpAddress(ipAddress);
            principal.lock();
         }

         if (principal != null) {
            LOG.info((String)"Successful disconnected authentication for '{}'", (Object)userName);
         } else {
            LOG.info((String)"Failed disconnected authentication for '{}'", (Object)userName);
         }
      } else {
         LOG.warn("No credentials available, check earlier WARN or ERROR messages");
      }

      return principal;
   }

   public void registerSession(SSOPrincipal principal) {
      this.sessionHandler.add(principal);
   }

   public DisconnectedSessionHandler getSessionHandler() {
      return this.sessionHandler;
   }
}
