package com.streamsets.datacollector.main;

import java.net.Authenticator;
import java.net.PasswordAuthentication;
import java.net.Authenticator.RequestorType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UserPasswordAuthenticator extends Authenticator {
   Logger LOG = LoggerFactory.getLogger(UserPasswordAuthenticator.class);

   protected PasswordAuthentication getPasswordAuthentication() {
      this.LOG.trace("Get password request for type {}", this.getRequestorType());
      if (this.getRequestorType() == RequestorType.PROXY) {
         String protocol = this.getRequestingProtocol().toLowerCase();
         ProxyInfo proxyInfo = this.retrieveInfoForProtocol(protocol);
         if ("http".equals(protocol) && proxyInfo.isEmpty()) {
            this.LOG.trace("Discarding missing proxy info for protocol http, loading https instead");
            proxyInfo = this.retrieveInfoForProtocol("https");
         }

         if (proxyInfo.isFor(this.getRequestingHost(), this.getRequestingPort())) {
            return new PasswordAuthentication(proxyInfo.username, proxyInfo.password.toCharArray());
         }
      }

      this.LOG.trace("Not returning any authentication info");
      return null;
   }

   private ProxyInfo retrieveInfoForProtocol(String protocol) {
      ProxyInfo info = new ProxyInfo();
      info.hostname = System.getProperty(protocol + ".proxyHost", "");
      info.port = System.getProperty(protocol + ".proxyPort", "");
      info.username = System.getProperty(protocol + ".proxyUser", "");
      info.password = System.getProperty(protocol + ".proxyPassword", "");
      this.LOG.trace("Retrieved proxy for protocol {}: hostname({}), port({})", new Object[]{protocol, info.hostname, info.port});
      return info;
   }

   private static class ProxyInfo {
      String hostname;
      String port;
      String username;
      String password;

      private ProxyInfo() {
      }

      public boolean isEmpty() {
         return this.hostname.isEmpty() && this.port.isEmpty() && this.username.isEmpty() && this.password.isEmpty();
      }

      public boolean isFor(String hostname, int port) {
         return this.hostname.equalsIgnoreCase(hostname) && port == Integer.parseInt(this.port);
      }

      // $FF: synthetic method
      ProxyInfo(Object x0) {
         this();
      }
   }
}
