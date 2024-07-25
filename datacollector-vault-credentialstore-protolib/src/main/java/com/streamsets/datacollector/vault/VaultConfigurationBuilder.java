package com.streamsets.datacollector.vault;

public final class VaultConfigurationBuilder {
   public static final String DEFAULT_ADDRESS = "http://localhost:8200";
   private String address = "http://localhost:8200";
   private String token = "";
   private int version = 1;
   private int openTimeout = 0;
   private ProxyOptions proxyOptions = ProxyOptionsBuilder.newProxyOptions().build();
   private int readTimeout = 0;
   private SslOptions sslOptions = SslOptionsBuilder.newSslOptions().build();
   private int timeout = 0;

   private VaultConfigurationBuilder() {
   }

   public static VaultConfigurationBuilder newVaultConfiguration() {
      return new VaultConfigurationBuilder();
   }

   public VaultConfigurationBuilder fromVaultConfiguration(VaultConfiguration conf) {
      return (new VaultConfigurationBuilder()).withAddress(conf.getAddress()).withToken(conf.getToken()).withVersion(conf.getVersion()).withOpenTimeout(conf.getOpenTimeout()).withProxyOptions(conf.getProxyOptions()).withReadTimeout(conf.getReadTimeout()).withSslOptions(conf.getSslOptions()).withTimeout(conf.getTimeout());
   }

   public VaultConfigurationBuilder withAddress(String address) {
      this.address = address;
      return this;
   }

   public VaultConfigurationBuilder withToken(String token) {
      this.token = token;
      return this;
   }

   public VaultConfigurationBuilder withVersion(int version) {
      this.version = version;
      return this;
   }

   public VaultConfigurationBuilder withOpenTimeout(int openTimeout) {
      this.openTimeout = openTimeout;
      return this;
   }

   public VaultConfigurationBuilder withProxyOptions(ProxyOptions proxyOptions) {
      this.proxyOptions = proxyOptions;
      return this;
   }

   public VaultConfigurationBuilder withReadTimeout(int readTimeout) {
      this.readTimeout = readTimeout;
      return this;
   }

   public VaultConfigurationBuilder withSslOptions(SslOptions sslOptions) {
      this.sslOptions = sslOptions;
      return this;
   }

   public VaultConfigurationBuilder withTimeout(int timeout) {
      this.timeout = timeout;
      return this;
   }

   public VaultConfiguration build() {
      return new VaultConfiguration(this.address, this.token, this.version, this.openTimeout, this.proxyOptions, this.readTimeout, this.sslOptions, this.timeout);
   }
}
