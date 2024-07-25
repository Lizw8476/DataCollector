package com.streamsets.datacollector.thycotic;

public class ThycoticConfiguration {
   private final String address;
   private final int openTimeout;
   private final int readTimeout;
   private final SslOptions sslOptions;
   private final int timeout;

   public ThycoticConfiguration(String address, int openTimeout, int readTimeout, SslOptions sslOptions, int timeout) {
      this.address = address;
      this.openTimeout = openTimeout;
      this.readTimeout = readTimeout;
      this.sslOptions = sslOptions;
      this.timeout = timeout;
   }

   public String getAddress() {
      return this.address;
   }

   public int getOpenTimeout() {
      return this.openTimeout;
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
