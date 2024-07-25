package com.streamsets.pipeline.lib.connection.snowflake.utils;

import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;

public interface SnowflakeUrlBuilder {
   String HTTPS_PREFIX = "https://%s";
   String JDBC_SNOWFLAKE_PREFIX = "jdbc:snowflake://%s";
   String SNOWFLAKE_COMPUTING_URL = "%s.snowflakecomputing.com";
   String PRIVATE_LINK_SNOWFLAKE_COMPUTING_URL = "%s.privatelink.snowflakecomputing.com";
   String OAUTH_TOKEN_REQUEST = "/oauth/token-request";

   SnowflakeConnection getConnection();

   String buildAccountIdentifier();

   default String getJdbcUrl() {
      return this.getConnection().useCustomUrl ? this.getConnection().customUrl.get() : String.format("jdbc:snowflake://%s", this.getComputingUrl());
   }

   default String getComputingUrl() {
      return this.getConnection().usePrivateLinkURL ? String.format("%s.privatelink.snowflakecomputing.com", this.buildAccountIdentifier()) : String.format("%s.snowflakecomputing.com", this.buildAccountIdentifier());
   }

   default String getOAuthRequestUrl() {
      return String.format("https://%s", this.getComputingUrl() + "/oauth/token-request");
   }
}
