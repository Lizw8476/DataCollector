package com.streamsets.pipeline.lib.jdbc;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Logger;

public class ProxyDriver implements Driver {
   private static final Logger PARENT_LOGGER = Logger.getLogger(ProxyDriver.class.getPackage().getName());
   private static final Logger LOGGER = Logger.getLogger(ProxyDriver.class.getName());

   public Connection connect(String url, Properties properties) throws SQLException {
      Driver proxy = ProxyDriverMap.proxy(url, null);
      if (proxy != null) {
         Connection connection = proxy.connect(url, properties);
         return connection;
      } else {
         throw new SQLException(new IllegalArgumentException(url));
      }
   }

   public boolean acceptsURL(String url) throws SQLException {
      boolean accept = false;
      Driver proxy = ProxyDriverMap.proxy(url, null);
      if (proxy != null) {
         accept = proxy.acceptsURL(url);
      }

      return accept;
   }

   public DriverPropertyInfo[] getPropertyInfo(String url, Properties properties) throws SQLException {
      Driver proxy = ProxyDriverMap.proxy(url, null);
      if (proxy != null) {
         DriverPropertyInfo[] info = proxy.getPropertyInfo(url, properties);
         return info;
      } else {
         throw new SQLException(new IllegalArgumentException(url));
      }
   }

   public int getMajorVersion() {
      return 0;
   }

   public int getMinorVersion() {
      return 0;
   }

   public boolean jdbcCompliant() {
      return true;
   }

   public Logger getParentLogger() {
      return PARENT_LOGGER;
   }
}
