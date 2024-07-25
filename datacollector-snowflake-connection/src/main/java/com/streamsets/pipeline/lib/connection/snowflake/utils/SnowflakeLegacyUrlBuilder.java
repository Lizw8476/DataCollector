package com.streamsets.pipeline.lib.connection.snowflake.utils;

import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeRegion;

public class SnowflakeLegacyUrlBuilder implements SnowflakeUrlBuilder {
   private final SnowflakeConnection connection;

   public SnowflakeLegacyUrlBuilder(SnowflakeConnection connection) {
      this.connection = connection;
   }

   public SnowflakeConnection getConnection() {
      return this.connection;
   }

   public String buildAccountIdentifier() {
      StringBuilder builder = new StringBuilder();
      builder.append(this.connection.account.get());
      if (!this.connection.snowflakeRegion.equals(SnowflakeRegion.AWS_US_WEST_2)) {
         builder.append(".");
         builder.append(this.getSnowflakeRegionId());
      }

      return builder.toString();
   }

   private String getSnowflakeRegionId() {
      String id;
      if (SnowflakeRegion.OTHER.equals(this.connection.snowflakeRegion)) {
         id = this.connection.customSnowflakeRegion.toLowerCase();
      } else {
         id = this.connection.snowflakeRegion.getLegacyLocator();
      }

      return id;
   }
}
