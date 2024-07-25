package com.streamsets.datacollector.security;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.security.auth.Subject;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.kerberos.KerberosPrincipal;
import javax.security.auth.kerberos.KerberosTicket;
import javax.security.auth.login.AppConfigurationEntry;
import javax.security.auth.login.LoginContext;
import javax.security.auth.login.LoginException;
import javax.security.auth.login.AppConfigurationEntry.LoginModuleControlFlag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SecurityContext {
   private static final Logger LOG = LoggerFactory.getLogger(SecurityContext.class);
   private static final long THIRTY_SECONDS_MS;
   private final SecurityConfiguration securityConfiguration;
   private LoginContext loginContext;
   private volatile Subject subject;
   private Thread renewalThread;
   private double renewalWindow;

   public SecurityContext(RuntimeInfo runtimeInfo, Configuration serviceConf) {
      this.securityConfiguration = new SecurityConfiguration(runtimeInfo, serviceConf);
      this.renewalWindow = this.computeRenewalWindow();
   }

   @VisibleForTesting
   double computeRenewalWindow() {
      return (50.0 + (double)(new Random()).nextInt(20)) / 100.0;
   }

   @VisibleForTesting
   double getRenewalWindow() {
      return this.renewalWindow;
   }

   @VisibleForTesting
   long getRenewalTime(long start, long end) {
      return start + (long)(this.getRenewalWindow() * (double)(end - start));
   }

   public SecurityConfiguration getSecurityConfiguration() {
      return this.securityConfiguration;
   }

   @VisibleForTesting
   long getTimeNow() {
      return System.currentTimeMillis();
   }

   @VisibleForTesting
   KerberosTicket getNewestTGT() {
      KerberosTicket tgt = null;
      Iterator var2 = this.getSubject().getPrivateCredentials(KerberosTicket.class).iterator();

      while(true) {
         KerberosTicket ticket;
         do {
            KerberosPrincipal principal;
            String principalName;
            do {
               if (!var2.hasNext()) {
                  return tgt;
               }

               ticket = (KerberosTicket)var2.next();
               principal = ticket.getServer();
               principalName = Utils.format("krbtgt/{}@{}", new Object[]{principal.getRealm(), principal.getRealm()});
            } while(!principalName.equals(principal.getName()));

            if (LOG.isTraceEnabled()) {
               String ticketString = "Found ticket: \nTicket Server: " + ticket.getServer().getName() + "\nAuth Time: " + ticket.getAuthTime() + "\nExpiry Time: " + ticket.getEndTime();
               LOG.trace(ticketString);
            } else {
               LOG.debug("Found Kerberos ticket '{}'", ticket.getServer().getName());
            }
         } while(tgt != null && !ticket.getEndTime().after(tgt.getEndTime()));

         tgt = ticket;
      }
   }

   private synchronized long calculateRenewalTime(KerberosTicket kerberosTicket) {
      long start = kerberosTicket.getStartTime().getTime();
      long end = kerberosTicket.getEndTime().getTime();
      long renewTime = this.getRenewalTime(start, end);
      if (LOG.isDebugEnabled()) {
         LOG.trace("Ticket: {}, numPrivateCredentials: {}, ticketStartTime: {}, ticketEndTime: {}, now: {}, renewalTime: {}", new Object[]{System.identityHashCode(kerberosTicket), this.getSubject().getPrivateCredentials(KerberosTicket.class).size(), new Date(start), new Date(end), new Date(), new Date(renewTime)});
      }

      return Math.max(1L, renewTime - System.currentTimeMillis());
   }

   private synchronized void relogin(int allowedRetries) {
      LOG.info("Attempting re-login");

      try {
         this.loginContext = this.createLoginContext();
      } catch (Exception var3) {
         if (allowedRetries > 0) {
            if (this.sleep(THIRTY_SECONDS_MS)) {
               this.relogin(allowedRetries - 1);
               return;
            }

            LOG.info("Interrupted, propagating original exception up");
         }

         throw new RuntimeException(Utils.format("Could not get Kerberos credentials: {}", new Object[]{var3.toString()}), var3);
      }
   }

   @VisibleForTesting
   boolean sleep(long millis) {
      try {
         Thread.sleep(millis);
         return true;
      } catch (InterruptedException var4) {
         return false;
      }
   }

   public synchronized void login() {
      if (this.subject != null) {
         throw new IllegalStateException(Utils.format("Service already login, Principal '{}'", new Object[]{this.subject.getPrincipals()}));
      } else {
         if (this.securityConfiguration.isKerberosEnabled()) {
            try {
               this.loginContext = this.createLoginContext();
               this.subject = this.loginContext.getSubject();
            } catch (Exception var4) {
               throw new RuntimeException(Utils.format("Could not get Kerberos credentials: {}", new Object[]{var4.toString()}), var4);
            }

            if (this.renewalThread == null) {
               this.renewalThread = new Thread() {
                  public void run() {
                     SecurityContext.LOG.debug("Starting renewal thread");
                     if (!SecurityContext.this.sleep(SecurityContext.THIRTY_SECONDS_MS)) {
                        SecurityContext.LOG.info("Interrupted, exiting renewal thread");
                     } else {
                        while(true) {
                           SecurityContext.LOG.trace("Renewal check starts");

                           try {
                              KerberosTicket lastExpiringTGT = SecurityContext.this.getNewestTGT();
                              if (lastExpiringTGT == null) {
                                 SecurityContext.LOG.warn("Could not obtain kerberos ticket, it may have expired already or it was logged out, will wait30 secs to attempt a relogin");
                                 SecurityContext.LOG.trace("Ticket not found, sleeping 30 secs and trying to login");
                                 if (!SecurityContext.this.sleep(SecurityContext.THIRTY_SECONDS_MS)) {
                                    SecurityContext.LOG.info("Interrupted, exiting renewal thread");
                                    return;
                                 }
                              } else {
                                 long renewalTimeMs = SecurityContext.this.calculateRenewalTime(lastExpiringTGT) - SecurityContext.THIRTY_SECONDS_MS;
                                 SecurityContext.LOG.trace("Ticket found time to renewal '{}ms', sleeping that time", renewalTimeMs);
                                 if (renewalTimeMs > 0L && !SecurityContext.this.sleep(renewalTimeMs)) {
                                    SecurityContext.LOG.info("Interrupted, exiting renewal thread");
                                    return;
                                 }
                              }

                              SecurityContext.LOG.debug("Triggering relogin");
                              Set oldTickets = SecurityContext.this.getSubject().getPrivateCredentials(KerberosTicket.class);
                              SecurityContext.this.relogin(3);
                              SecurityContext.this.getSubject().getPrivateCredentials().removeAll(oldTickets);
                           } catch (Exception var4) {
                              SecurityContext.LOG.error("Stopping renewal thread because of exception: " + var4, var4);
                              return;
                           } catch (Throwable var5) {
                              SecurityContext.LOG.error("Error in renewal thread: " + var5, var5);
                              return;
                           }
                        }
                     }
                  }
               };
               List principals = new ArrayList();
               Iterator var2 = this.subject.getPrincipals().iterator();

               while(var2.hasNext()) {
                  Principal p = (Principal)var2.next();
                  principals.add(p.getName());
               }

               this.renewalThread.setName("Kerberos-Renewal-Thread-" + Joiner.on(",").join(principals));
               this.renewalThread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
               this.renewalThread.setDaemon(true);
               this.renewalThread.start();
            }
         } else {
            this.subject = new Subject();
         }

         LOG.debug("Login. Kerberos enabled '{}', Principal '{}'", this.securityConfiguration.isKerberosEnabled(), this.subject.getPrincipals());
      }
   }

   public synchronized void logout() {
      if (this.subject != null) {
         LOG.debug("Logout. Kerberos enabled '{}', Principal '{}'", this.securityConfiguration.isKerberosEnabled(), this.subject.getPrincipals());
         if (this.loginContext != null) {
            try {
               this.loginContext.logout();
            } catch (LoginException var5) {
               LOG.warn("Error while doing logout from Kerberos: {}", var5.toString(), var5);
            } finally {
               this.loginContext = null;
            }
         }

         this.subject = null;
      }

   }

   public synchronized Subject getSubject() {
      return this.subject;
   }

   private LoginContext createLoginContext() throws Exception {
      String principalName = this.securityConfiguration.getKerberosPrincipal();
      if (this.subject == null) {
         Set principals = new HashSet();
         principals.add(new KerberosPrincipal(principalName));
         this.subject = new Subject(false, principals, new HashSet(), new HashSet());
      }

      LoginContext context = new LoginContext("", this.subject, null, new KeytabKerberosConfiguration(principalName, new File(this.securityConfiguration.getKerberosKeytab()), true));
      context.login();
      LOG.info("Login, principal '{}'", principalName);
      return context;
   }

   private static String getJvmKrb5LoginModuleName() {
      return System.getProperty("java.vendor").contains("IBM") ? "com.ibm.security.auth.module.Krb5LoginModule" : "com.sun.security.auth.module.Krb5LoginModule";
   }

   static {
      THIRTY_SECONDS_MS = TimeUnit.SECONDS.toMillis(30L);
   }

   private static class KeytabKerberosConfiguration extends javax.security.auth.login.Configuration {
      private String principal;
      private String keytab;
      private boolean isInitiator;

      public KeytabKerberosConfiguration(String principal, File keytab, boolean client) {
         this.principal = principal;
         this.keytab = keytab.getAbsolutePath();
         this.isInitiator = client;
      }

      public AppConfigurationEntry[] getAppConfigurationEntry(String name) {
         Map options = new HashMap();
         options.put("keyTab", this.keytab);
         options.put("principal", this.principal);
         options.put("useKeyTab", "true");
         options.put("storeKey", "true");
         options.put("doNotPrompt", "true");
         options.put("refreshKrb5Config", "true");
         options.put("isInitiator", Boolean.toString(this.isInitiator));
         options.put("debug", System.getProperty("sun.security.krb5.debug", "true"));
         return new AppConfigurationEntry[]{new AppConfigurationEntry(SecurityContext.getJvmKrb5LoginModuleName(), LoginModuleControlFlag.REQUIRED, options)};
      }
   }
}
