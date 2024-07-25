package com.streamsets.datacollector.thycotic;

public class SslOptions {
   private final String enabledProtocols;
   private final String trustStoreFile;
   private final String trustStorePassword;
   private final boolean sslVerify;
   private final int sslTimeout;

   public SslOptions(String enabledProtocols, String trustStoreFile, String trustStorePassword, boolean sslVerify, int sslTimeout) {
      this.enabledProtocols = enabledProtocols;
      this.trustStoreFile = trustStoreFile;
      this.trustStorePassword = trustStorePassword;
      this.sslVerify = sslVerify;
      this.sslTimeout = sslTimeout;
   }

   public String getEnabledProtocols() {
      return this.enabledProtocols;
   }

   public String getTrustStoreFile() {
      return this.trustStoreFile;
   }

   public String getTrustStorePassword() {
      return this.trustStorePassword;
   }

   public boolean isSslVerify() {
      return this.sslVerify;
   }

   public int getSslTimeout() {
      return this.sslTimeout;
   }
}
