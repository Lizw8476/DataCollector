package com.streamsets.pipeline.stage.lib.common.snowflake.driver;

import com.google.common.annotations.VisibleForTesting;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import net.snowflake.client.jdbc.SnowflakeDriver;

public class SnowflakeDriverWrapper extends SnowflakeDriver {
   public static final String SNOWFLAKE_JDBC_PREFIX = "jdbc:snowflake";
   private static final ThreadLocal extraPropertiesThreadLocal = new ThreadLocal();
   private final Properties extraProperties;

   public SnowflakeDriverWrapper() {
      this.extraProperties = extraPropertiesThreadLocal.get() == null ? new Properties() : (Properties)extraPropertiesThreadLocal.get();
   }

   public static void setExtraProperties(Properties properties) {
      extraPropertiesThreadLocal.set(properties);
   }

   @VisibleForTesting
   protected static Properties getExtraProperties() {
      return (Properties)extraPropertiesThreadLocal.get();
   }

   public Connection connect(String url, Properties properties) throws SQLException {
      properties.putAll(this.extraProperties);
      return this.doConnect(url, properties);
   }

   @VisibleForTesting
   protected Connection doConnect(String url, Properties properties) throws SQLException {
      return super.connect(url, properties);
   }

   public boolean acceptsURL(String url) {
      return url != null && url.startsWith("jdbc:snowflake");
   }
}
