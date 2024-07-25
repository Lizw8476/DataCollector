package com.streamsets.pipeline.lib.connection.snowflake.utils;

import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import org.apache.commons.lang3.StringUtils;

public class ConnectionConfigurationChooser {
   private final String snowflakeConnectionSelection;
   private final SnowflakeConnection snowflakeConnection;

   public boolean isConnectionSelectManual() {
      return this.snowflakeConnectionSelection.equals("MANUAL");
   }

   public String getWarehouse(String overrideWarehouse) {
      return !this.isConnectionSelectManual() && StringUtils.isNotBlank(overrideWarehouse) ? overrideWarehouse : this.snowflakeConnection.warehouse;
   }

   public String getDatabase(String overrideDatabase) {
      return !this.isConnectionSelectManual() && StringUtils.isNotBlank(overrideDatabase) ? overrideDatabase : this.snowflakeConnection.database;
   }

   public String getSchema(String overrideSchema) {
      return !this.isConnectionSelectManual() && StringUtils.isNotBlank(overrideSchema) ? overrideSchema : this.snowflakeConnection.schema;
   }

   public Object valueOrConnectionValue(Object value, Object connectionValue) {
      return this.isConnectionSelectManual() ? connectionValue : value;
   }

   public ConnectionConfigurationChooser(String snowflakeConnectionSelection, SnowflakeConnection snowflakeConnection) {
      this.snowflakeConnectionSelection = snowflakeConnectionSelection;
      this.snowflakeConnection = snowflakeConnection;
   }
}
