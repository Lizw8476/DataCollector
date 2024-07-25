package com.streamsets.pipeline.stage.lib;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeAuthenticationMethod;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.connection.snowflake.utils.SnowflakeOAuthProvider;
import com.streamsets.stage.config.utils.RecoverableDataSource;
import com.zaxxer.hikari.HikariConfig;

public class SnowflakeDataSource extends RecoverableDataSource {
   private final SnowflakeConnection connection;
   private final SnowflakeOAuthProvider oAuthProvider;

   public SnowflakeDataSource(HikariConfig config, Stage.Context context, SnowflakeConnection connection) {
      super(config, context);
      this.connection = connection;
      if (connection.snowflakeAuthenticationMethod.equals(SnowflakeAuthenticationMethod.OAUTH)) {
         this.oAuthProvider = new SnowflakeOAuthProvider(connection);
         config.setPassword(this.oAuthProvider.getAccessToken());
      } else {
         this.oAuthProvider = null;
      }

   }

   public synchronized void restartPool() {
      if (this.connection.snowflakeAuthenticationMethod.equals(SnowflakeAuthenticationMethod.OAUTH)) {
         this.getHikariConfig().setPassword(this.oAuthProvider.getAccessToken());
      }

      super.restartPool();
   }
}
