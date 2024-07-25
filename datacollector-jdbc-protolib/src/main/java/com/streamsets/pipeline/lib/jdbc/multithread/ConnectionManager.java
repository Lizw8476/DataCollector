package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConnectionManager {
   private static final Logger LOGGER = LoggerFactory.getLogger(ConnectionManager.class);
   private final DatabaseVendor vendor;
   private final HikariDataSource hikariDataSource;
   private final ThreadLocal threadLocalConnection;
   private final Set connectionsToCloseDuringDestroy;
   private final JdbcUtil jdbcUtil;

   public ConnectionManager(HikariDataSource hikariDataSource) {
      this(DatabaseVendor.UNKNOWN, hikariDataSource);
   }

   public ConnectionManager(DatabaseVendor vendor, HikariDataSource hikariDataSource) {
      this.vendor = vendor;
      this.hikariDataSource = hikariDataSource;
      this.connectionsToCloseDuringDestroy = new HashSet();
      this.threadLocalConnection = new ThreadLocal();
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
   }

   private synchronized Connection getNewConnection() throws SQLException {
      Connection newConnection = this.hikariDataSource.getConnection();
      if (LOGGER.isDebugEnabled()) {
         LOGGER.debug("connection transaction level: {}", newConnection.getTransactionIsolation());
         LOGGER.debug("connection auto commit: {}", newConnection.getAutoCommit());
      }

      this.connectionsToCloseDuringDestroy.add(newConnection);
      return newConnection;
   }

   public Connection getConnection() throws SQLException {
      if (this.threadLocalConnection.get() == null) {
         this.threadLocalConnection.set(this.getNewConnection());
      }

      return (Connection)this.threadLocalConnection.get();
   }

   public void closeConnection() {
      LOGGER.debug("Closing connection");
      Connection connectionToRemove = (Connection)this.threadLocalConnection.get();
      this.jdbcUtil.closeQuietly(connectionToRemove);
      if (connectionToRemove != null) {
         synchronized(this) {
            this.connectionsToCloseDuringDestroy.remove(connectionToRemove);
         }
      }

      this.threadLocalConnection.set(null);
   }

   public synchronized void closeAll() {
      LOGGER.debug("Closing all connections");
      Set<Connection> var10000 = this.connectionsToCloseDuringDestroy;
      JdbcUtil var10001 = this.jdbcUtil;
      Objects.requireNonNull(var10001);
      var10000.forEach(var10001::closeQuietly);
   }

   public DatabaseVendor getVendor() {
      return this.vendor;
   }
}
