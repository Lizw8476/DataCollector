package com.streamsets.datacollector.thycotic;

public class ThycoticConfigurationBuilder {
   public static final String DEFAULT_ADDRESS = "http://localhost:18630";
   private String address = "http://localhost:18630";
   private int openTimeout = 0;
   private int readTimeout = 0;
   private SslOptions sslOptions = SslOptionsBuilder.newSslOptions().build();
   private int timeout = 0;

   private ThycoticConfigurationBuilder() {
   }

   public static ThycoticConfigurationBuilder newThycoticConfiguration() {
      return new ThycoticConfigurationBuilder();
   }

   public ThycoticConfigurationBuilder fromVaultConfiguration(ThycoticConfiguration conf) {
      return (new ThycoticConfigurationBuilder()).withAddress(conf.getAddress()).withOpenTimeout(conf.getOpenTimeout()).withReadTimeout(conf.getReadTimeout()).withSslOptions(conf.getSslOptions()).withTimeout(conf.getTimeout());
   }

   public ThycoticConfigurationBuilder withAddress(String address) {
      this.address = address;
      return this;
   }

   public ThycoticConfigurationBuilder withOpenTimeout(int openTimeout) {
      this.openTimeout = openTimeout;
      return this;
   }

   public ThycoticConfigurationBuilder withReadTimeout(int readTimeout) {
      this.readTimeout = readTimeout;
      return this;
   }

   public ThycoticConfigurationBuilder withSslOptions(SslOptions sslOptions) {
      this.sslOptions = sslOptions;
      return this;
   }

   public ThycoticConfigurationBuilder withTimeout(int timeout) {
      this.timeout = timeout;
      return this;
   }

   public ThycoticConfiguration build() {
      return new ThycoticConfiguration(this.address, this.openTimeout, this.readTimeout, this.sslOptions, this.timeout);
   }
}
