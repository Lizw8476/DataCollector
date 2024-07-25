package com.streamsets.datacollector.vault;

public final class ProxyOptionsBuilder {
   private String address;
   private int port = 8080;
   private String username;
   private String password;

   private ProxyOptionsBuilder() {
   }

   public static ProxyOptionsBuilder newProxyOptions() {
      return new ProxyOptionsBuilder();
   }

   public ProxyOptionsBuilder withProxyAddress(String proxyAddress) {
      this.address = proxyAddress;
      return this;
   }

   public ProxyOptionsBuilder withProxyPort(int proxyPort) {
      this.port = proxyPort;
      return this;
   }

   public ProxyOptionsBuilder withProxyUsername(String proxyUsername) {
      this.username = proxyUsername;
      return this;
   }

   public ProxyOptionsBuilder withProxyPassword(String proxyPassword) {
      this.password = proxyPassword;
      return this;
   }

   public ProxyOptions build() {
      return new ProxyOptions(this.address, this.port, this.username, this.password);
   }
}
