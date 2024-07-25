package com.streamsets.pipeline.lib.connection.snowflake.utils;

import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;

public class SnowflakePreferredUrlBuilder implements SnowflakeUrlBuilder {
   public static final String DELIMITER = "-";
   private final SnowflakeConnection connection;

   public SnowflakePreferredUrlBuilder(SnowflakeConnection connection) {
      this.connection = connection;
   }

   public SnowflakeConnection getConnection() {
      return this.connection;
   }

   public String buildAccountIdentifier() {
      return this.connection.organization.get() + "-" + this.connection.account.get();
   }
}
