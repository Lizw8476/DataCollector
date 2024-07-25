package com.streamsets.datacollector.thycotic;

public final class SslOptionsBuilder {
   public static final String DEFAULT_PROTOCOLS = "TLSv1.2,TLSv1.3";
   private String enabledProtocols = "TLSv1.2,TLSv1.3";
   private String trustStoreFile;
   private String trustStorePassword;
   private boolean sslVerify = true;
   private int sslTimeout = 0;

   private SslOptionsBuilder() {
   }

   public static SslOptionsBuilder newSslOptions() {
      return new SslOptionsBuilder();
   }

   public SslOptionsBuilder withEnabledProtocols(String enabledCiphers) {
      this.enabledProtocols = enabledCiphers;
      return this;
   }

   public SslOptionsBuilder withTrustStoreFile(String trustStoreFile) {
      this.trustStoreFile = trustStoreFile;
      return this;
   }

   public SslOptionsBuilder withTrustStorePassword(String trustStorePassword) {
      this.trustStorePassword = trustStorePassword;
      return this;
   }

   public SslOptionsBuilder withSslVerify(boolean sslVerify) {
      this.sslVerify = sslVerify;
      return this;
   }

   public SslOptionsBuilder withSslTimeout(int sslTimeout) {
      this.sslTimeout = sslTimeout;
      return this;
   }

   public SslOptions build() {
      return new SslOptions(this.enabledProtocols, this.trustStoreFile, this.trustStorePassword, this.sslVerify, this.sslTimeout);
   }
}
