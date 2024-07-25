package com.streamsets.datacollector.vault;

public class VaultConfiguration {
   private final String address;
   private final String token;
   private final int version;
   private final int openTimeout;
   private final ProxyOptions proxyOptions;
   private final int readTimeout;
   private final SslOptions sslOptions;
   private final int timeout;

   public VaultConfiguration(String address, String token, int version, int openTimeout, ProxyOptions proxyOptions, int readTimeout, SslOptions sslOptions, int timeout) {
      this.address = address;
      this.token = token;
      this.version = version;
      this.openTimeout = openTimeout;
      this.proxyOptions = proxyOptions;
      this.readTimeout = readTimeout;
      this.sslOptions = sslOptions;
      this.timeout = timeout;
   }

   public String getAddress() {
      return this.address;
   }

   public String getToken() {
      return this.token;
   }

   public int getVersion() {
      return this.version;
   }

   public int getOpenTimeout() {
      return this.openTimeout;
   }

   public ProxyOptions getProxyOptions() {
      return this.proxyOptions;
   }

   public int getReadTimeout() {
      return this.readTimeout;
   }

   public SslOptions getSslOptions() {
      return this.sslOptions;
   }

   public int getTimeout() {
      return this.timeout;
   }
}
