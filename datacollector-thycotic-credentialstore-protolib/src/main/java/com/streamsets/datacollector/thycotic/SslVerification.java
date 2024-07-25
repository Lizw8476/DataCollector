package com.streamsets.datacollector.thycotic;

import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.common.base.Strings;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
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

public class SslVerification {
   private static final String X509 = "SunX509";
   private static final String TLS = "TLS";

   public SslVerification(ThycoticConfiguration conf) {
      NetHttpTransport.Builder transportBuilder = new NetHttpTransport.Builder();
      if (!conf.getSslOptions().isSslVerify()) {
         try {
            transportBuilder.doNotValidateCertificate();
         } catch (GeneralSecurityException var4) {
            throw new ThycoticRuntimeException("Error disabling SSL certificate verification: " + var4.toString(), var4);
         }
      } else if (conf.getAddress().startsWith("https")) {
         transportBuilder.setSslSocketFactory(this.getSSLSocketFactory(conf.getSslOptions()));
      }

   }

   private SSLSocketFactory getSSLSocketFactory(SslOptions sslOptions) {
      try {
         KeyStore trustStore = KeyStore.getInstance("jks");
         SSLContext sslContext = SSLContext.getInstance("TLS");
         TrustManager[] trustManagers = this.getTrustManagers(Strings.isNullOrEmpty(sslOptions.getTrustStoreFile()) ? null : trustStore);
         sslContext.init(this.getKeyManagers(trustStore, sslOptions), trustManagers, null);
         sslContext.getDefaultSSLParameters().setProtocols(sslOptions.getEnabledProtocols().split(","));
         return sslContext.getSocketFactory();
      } catch (GeneralSecurityException | IOException var5) {
         throw new ThycoticRuntimeException("Failed to initialize SSL: " + var5.toString(), var5);
      }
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

   private KeyManager[] getKeyManagers(KeyStore trustStore, SslOptions sslOptions) throws GeneralSecurityException, IOException {
      if (sslOptions.getTrustStoreFile() != null && !sslOptions.getTrustStoreFile().isEmpty()) {
         InputStream is = new FileInputStream(sslOptions.getTrustStoreFile());

         try {
            trustStore.load(is, sslOptions.getTrustStorePassword().toCharArray());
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
         trustStore.load(null, (char[])null);
      }

      KeyManagerFactory keyMgrFactory = KeyManagerFactory.getInstance("SunX509");
      keyMgrFactory.init(trustStore, sslOptions.getTrustStorePassword().toCharArray());
      return keyMgrFactory.getKeyManagers();
   }
}
