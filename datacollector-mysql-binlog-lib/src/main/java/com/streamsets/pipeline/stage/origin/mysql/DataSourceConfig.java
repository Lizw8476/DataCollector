package com.streamsets.pipeline.stage.origin.mysql;

public class DataSourceConfig {
   public final String hostname;
   public final String username;
   public final String password;
   public final int port;
   public final boolean useSSL;
   public final int serverId;

   public DataSourceConfig(String hostname, String username, String password, int port, boolean useSSL, int serverId) {
      this.hostname = hostname;
      this.username = username;
      this.password = password;
      this.port = port;
      this.useSSL = useSSL;
      this.serverId = serverId;
   }
}
