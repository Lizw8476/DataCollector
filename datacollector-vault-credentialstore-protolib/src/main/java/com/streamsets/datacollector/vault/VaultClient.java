package com.streamsets.datacollector.vault;

import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.common.base.Strings;
import com.streamsets.datacollector.vault.api.Authenticate;
import com.streamsets.datacollector.vault.api.Logical;
import com.streamsets.datacollector.vault.api.VaultException;
import com.streamsets.datacollector.vault.api.sys.Sys;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Proxy.Type;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

public class VaultClient {
   private static final String X509 = "SunX509";
   private static final String TLS = "TLS";
   private final Authenticate authenticate;
   private final Logical logical;
   private final Sys sys;

   public VaultClient(VaultConfiguration conf) {
      NetHttpTransport.Builder transportBuilder = (new NetHttpTransport.Builder()).setProxy(this.getProxy(conf.getProxyOptions()));
      if (!conf.getSslOptions().isSslVerify()) {
         try {
            transportBuilder.doNotValidateCertificate();
         } catch (GeneralSecurityException var6) {
            throw new VaultRuntimeException("Error disabling SSL certificate verification: " + var6.toString(), var6);
         }
      } else if (conf.getAddress().startsWith("https")) {
         transportBuilder.setSslSocketFactory(this.getSSLSocketFactory(conf.getSslOptions()));
      }

      HttpTransport httpTransport = transportBuilder.build();

      try {
         this.authenticate = new Authenticate(conf, httpTransport);
         this.logical = new Logical(conf, httpTransport);
         this.sys = new Sys(conf, httpTransport);
      } catch (VaultException var5) {
         throw new VaultRuntimeException(var5);
      }
   }

   private SSLSocketFactory getSSLSocketFactory(SslOptions sslOptions) {
      try {
         KeyStore trustStore = this.initializeTrustStore(KeyStore.getInstance("JKS"), sslOptions);
         SSLContext sslContext = SSLContext.getInstance("TLS");
         TrustManager[] trustManagers = this.getTrustManagers(Strings.isNullOrEmpty(sslOptions.getTrustStoreFile()) ? null : trustStore);
         KeyManager[] keyManagers = this.getKeyManagers(trustStore, sslOptions.getTrustStorePassword());
         sslContext.init(keyManagers, trustManagers, null);
         sslContext.getDefaultSSLParameters().setProtocols(sslOptions.getEnabledProtocols().split(","));
         return sslContext.getSocketFactory();
      } catch (GeneralSecurityException | IOException var6) {
         throw new VaultRuntimeException("Failed to initialize SSL: " + var6.toString(), var6);
      }
   }

   private KeyStore initializeTrustStore(KeyStore keystore, SslOptions sslOptions) throws GeneralSecurityException, IOException {
      if (sslOptions.getTrustStoreFile() != null && !sslOptions.getTrustStoreFile().isEmpty()) {
         InputStream is = new FileInputStream(sslOptions.getTrustStoreFile());

         try {
            keystore.load(is, sslOptions.getTrustStorePassword().toCharArray());
         } catch (Throwable var7) {
            try {
               is.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         is.close();
      } else {
         keystore.load(null, (char[])null);
      }

      return keystore;
   }

   private TrustManager[] getTrustManagers(KeyStore keystore) throws GeneralSecurityException {
      TrustManager[] trustManagers = new TrustManager[1];
      TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance("SunX509");
      trustManagerFactory.init(keystore);
      TrustManager[] var4 = trustManagerFactory.getTrustManagers();
      int var5 = var4.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         TrustManager trustManager1 = var4[var6];
         if (trustManager1 instanceof X509TrustManager) {
            trustManagers[0] = trustManager1;
            break;
         }
      }

      return trustManagers;
   }

   private KeyManager[] getKeyManagers(KeyStore trustStore, String password) throws GeneralSecurityException {
      KeyManagerFactory keyMgrFactory = KeyManagerFactory.getInstance("SunX509");
      keyMgrFactory.init(trustStore, password.toCharArray());
      return keyMgrFactory.getKeyManagers();
   }

   private Proxy getProxy(ProxyOptions proxyOptions) {
      return proxyOptions.getAddress() != null && !proxyOptions.getAddress().isEmpty() ? new Proxy(Type.HTTP, new InetSocketAddress(proxyOptions.getAddress(), proxyOptions.getPort())) : null;
   }

   public Authenticate authenticate() {
      return this.authenticate;
   }

   public Logical logical() {
      return this.logical;
   }

   public Sys sys() {
      return this.sys;
   }
}
