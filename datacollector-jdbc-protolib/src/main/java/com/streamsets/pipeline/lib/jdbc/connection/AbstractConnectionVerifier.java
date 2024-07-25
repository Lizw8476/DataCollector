package com.streamsets.pipeline.lib.jdbc.connection;

import com.google.common.base.Joiner;
import com.google.common.collect.Maps;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractConnectionVerifier.class);
   private static final String ITEM_DELIMITER = " - ";
   private static final String ENTRY_DELIMITER = ": ";
   private static final String USER_PROPERTY = "user";
   private static final String USERNAME_PROPERTY = "username";
   private static final String PASSWORD_PROPERTY = "password";
   private static final String CONNECTION_STRING_PARAM = "connection.connectionString";
   private static final Set EXCLUDED_ENTRIES = new HashSet(Arrays.asList("user", "username", "password"));
   private static final String SYSTEM_SETTING_DRIVERS_LOAD = "com.streamsets.pipeline.stage.jdbc.drivers.load";
   private static final String DRIVER_DELIMITER = ",";
   private List vendorDrivers;

   protected abstract AbstractJdbcConnection getConnection();

   protected String getType() {
      return null;
   }

   protected DatabaseVendor getDatabaseVendor() {
      return null;
   }

   protected List initConnection() {
      List issues = this.connect();
      if (!issues.isEmpty()) {
         issues = this.prepare();
         if (issues.isEmpty()) {
            issues = this.connect();
         }
      }

      return issues;
   }

   private List connect() {
      List issues = new ArrayList();
      if (this.getDatabaseVendor() != null && !DatabaseVendor.forUrl(this.getConnection().connectionString).equals(this.getDatabaseVendor())) {
         LOG.debug(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_45, new Object[]{this.getType()}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue("JDBC", "connection.connectionString", JdbcInitErrors.JDBC_INIT_45, new Object[]{this.getType()}));
      } else {
         Properties connectionProperties = new Properties();
         if (this.getConnection().useCredentials) {
            connectionProperties.put("user", this.getConnection().username.get());
            connectionProperties.put("password", this.getConnection().password.get());
         }

         String errorInformation;
         try {
            Connection connection = DriverManager.getConnection(this.getConnection().connectionString, connectionProperties);

            try {
               LOG.debug("Successfully connected to the database at {}", this.getConnection().connectionString);
            } catch (Throwable var7) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException var8) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
            ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var8);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var8, new Object[]{errorInformation}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue("JDBC", "connection.connectionString", errorCode, new Object[]{errorInformation, var8}));
         } catch (Exception var9) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
            LOG.debug(ErrorLogFormatter.formatException(JdbcErrors.JDBC_00, var9, new Object[]{errorInformation}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue("JDBC", "connection.connectionString", JdbcErrors.JDBC_00, new Object[]{errorInformation, var9}));
         }
      }

      return issues;
   }

   private List prepare() {
      List issues = new ArrayList();
      this.ensureDrivers();

      try {
         this.detectConflictingDrivers();
      } catch (SQLException var5) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var5);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var5, new Object[]{errorInformation}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue("JDBC", "connection.connectionString", errorCode, new Object[]{errorInformation, var5}));
      }

      return issues;
   }

   private void ensureDrivers() {
      Set loadedDrivers = new HashSet();
      Collections.list(DriverManager.getDrivers()).forEach((driverx) -> {
         loadedDrivers.add(driverx.getClass().getName());
      });
      LOG.debug("Exploring Service Loader for available JDBC 4 drivers");
      Iterator var2 = ServiceLoader.load(Driver.class).iterator();

      while(var2.hasNext()) {
         Driver driver = (Driver)var2.next();
         if (loadedDrivers.contains(driver.getClass().getName())) {
            LOG.debug("Driver {} already loaded from {}", driver.getClass().getName(), this.getClassJarLocation(driver.getClass()));
         } else {
            LOG.debug("Driver {} wasn't yet registered. Registering it", driver.getClass().getName());

            try {
               DriverManager.registerDriver(driver);
               loadedDrivers.add(driver.getClass().getName());
            } catch (SQLException var7) {
               LOG.error("Explicit registration of driver {} failed: {}", new Object[]{driver.getClass().getName(), getExceptionMessage(var7), var7});
            }
         }
      }

      this.loadVendorDrivers(loadedDrivers);
      LOG.debug("Loading user configured drivers");
      String explicitDrivers = ((Source.Context)this.getContext()).getConfiguration().get("com.streamsets.pipeline.stage.jdbc.drivers.load", "");
      String[] var9 = explicitDrivers.split(",");
      int var4 = var9.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         String driver = var9[var5];
         this.ensureDriverIfNeeded(loadedDrivers, driver);
      }

      LOG.info("Currently Registered JDBC drivers:");
      Collections.list(DriverManager.getDrivers()).forEach((driverx) -> {
         LOG.info("Driver class {} (version {}.{}) from {}", new Object[]{driverx.getClass().getName(), driverx.getMajorVersion(), driverx.getMinorVersion(), this.getClassJarLocation(driverx.getClass())});
      });
   }

   private void loadVendorDrivers(Set loadedDrivers) {
      LOG.debug("Loading known JDBC drivers");
      DatabaseVendor[] var2 = DatabaseVendor.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         DatabaseVendor vendor = var2[var4];
         if (vendor.getDrivers() != null) {
            Iterator var6 = vendor.getDrivers().iterator();

            while(var6.hasNext()) {
               String driver = (String)var6.next();
               this.ensureDriverIfNeeded(loadedDrivers, driver);
            }
         }
      }

   }

   private void ensureDriverIfNeeded(Set loadedDrivers, String driver) {
      try {
         Class clazz = Class.forName(driver);
         if (loadedDrivers.contains(clazz.getName())) {
            LOG.debug("Driver {} already known", driver);
         } else {
            DriverManager.registerDriver((Driver)clazz.getDeclaredConstructor().newInstance());
            loadedDrivers.add(clazz.getName());
         }
      } catch (Throwable var4) {
         LOG.debug("Unable to preload driver {}: {}", driver, var4.getClass().getSimpleName());
      }

   }

   private void detectConflictingDrivers() throws SQLException {
      if (this.vendorDrivers == null) {
         this.vendorDrivers = new ArrayList();
         Map matchingDriversByLocation = new HashMap();
         Map matchingDriversByName = new HashMap();
         Enumeration drivers = DriverManager.getDrivers();

         while(drivers.hasMoreElements()) {
            Driver driver = (Driver)drivers.nextElement();

            try {
               if (driver.acceptsURL(this.getConnection().connectionString)) {
                  ((Set)matchingDriversByLocation.computeIfAbsent(this.getClassJarLocation(driver.getClass()), (key) -> {
                     return new HashSet();
                  })).add(driver);
                  ((Set)matchingDriversByName.computeIfAbsent(driver.getClass().getName(), (key) -> {
                     return new HashSet();
                  })).add(driver);
               }
            } catch (SQLException var8) {
               LOG.debug("Ignoring exception while looking for conflicting drivers in the classpath: {}", this.getConnection().connectionString, var8);
            }
         }

         if (matchingDriversByLocation.size() > 1) {
            DatabaseVendor vendor = DatabaseVendor.forUrl(this.getConnection().connectionString);
            if (vendor == DatabaseVendor.UNKNOWN) {
               LOG.warn("Multiple matching JDBC drivers. Connection driver will be picked non-deterministically: {} - {}", this.getConnection().connectionString, this.mapToString(matchingDriversByLocation));
            } else {
               if (vendor.getDrivers().size() > 0) {
                  Iterator var5 = vendor.getDrivers().iterator();

                  while(var5.hasNext()) {
                     String driverName = (String)var5.next();
                     Driver driver = this.getClassloaderDriver(driverName, matchingDriversByName);
                     if (driver != null) {
                        this.vendorDrivers.add(driver);
                     }
                  }
               }

               LOG.warn("Multiple matching JDBC drivers. Connection prioritized driver will be picked non-deterministically: {} - {}", this.getConnection().connectionString, this.mapToString(matchingDriversByLocation));
            }
         }

      }
   }

   private Connection getConnection(String url, Properties properties) throws SQLException {
      return this.getDriver(url, properties).connect(url, properties);
   }

   private Driver getFirstMatchingDriver(String url, Properties properties) {
      Driver matchingDriver = null;
      Iterator var4 = this.vendorDrivers.iterator();

      while(var4.hasNext()) {
         Driver driver = (Driver)var4.next();

         try {
            Connection connection = driver.connect(url, properties);

            try {
               LOG.debug("Selected driver {} as the first matching driver for connection {} - {}", new Object[]{driver.getClass().getName(), url, this.driverPropertiesToString(properties)});
               matchingDriver = driver;
            } catch (Throwable var10) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (connection != null) {
               connection.close();
            }
            break;
         } catch (SQLException var11) {
            LOG.debug("Driver {} not valid for connection {} - {}. Trying next available driver...", new Object[]{driver.getClass().getName(), url, this.driverPropertiesToString(properties)});
         }
      }

      if (matchingDriver == null) {
         if (this.vendorDrivers.isEmpty()) {
            LOG.debug("No matching driver found. Mo driver available one: {} - {}", url, this.driverPropertiesToString(properties));
         } else {
            matchingDriver = (Driver)this.vendorDrivers.get(0);
            LOG.debug("No matching driver found. Returning the first available one: {} - {} - {}", new Object[]{((Driver)this.vendorDrivers.get(0)).getClass().getName(), url, this.driverPropertiesToString(properties)});
         }
      }

      return matchingDriver;
   }

   private String getClassJarLocation(Class clazz) {
      return clazz.getProtectionDomain().getCodeSource().getLocation().toString();
   }

   private Driver getClassloaderDriver(String name, Map drivers) {
      Driver driver = null;
      Set matchingDrivers = (Set)drivers.get(name);
      if (matchingDrivers != null) {
         Iterator matchingDriversIterator = matchingDrivers.iterator();
         if (matchingDriversIterator.hasNext()) {
            driver = (Driver)matchingDriversIterator.next();
         }
      }

      return driver;
   }

   private Driver getDriver(String url, Properties properties) throws SQLException {
      this.detectConflictingDrivers();
      return !this.vendorDrivers.isEmpty() ? this.getFirstMatchingDriver(url, properties) : DriverManager.getDriver(url);
   }

   private String getDriverClass(String url, Properties properties) throws SQLException {
      return this.getDriver(url, properties).getClass().getName();
   }

   private String getDriverName(String url, Properties properties) throws SQLException {
      return this.getDriverClass(url, properties);
   }

   private Properties getConnectionProperties() {
      Properties customConnectionProperties = new Properties();
      return customConnectionProperties;
   }

   private Properties addConnectionProperties(Map additionalConnectionProperties) {
      Properties connectionProperties = this.getConnectionProperties();
      Iterator var3 = additionalConnectionProperties.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry property = (Map.Entry)var3.next();
         connectionProperties.setProperty((String)property.getKey(), (String)property.getValue());
      }

      return connectionProperties;
   }

   private String mapToString(Map map) {
      return Joiner.on(" - ").withKeyValueSeparator(": ").join(map);
   }

   private String driverPropertiesToString(Properties properties) {
      return Joiner.on(" - ").withKeyValueSeparator(": ").join((Map)Maps.newHashMap(Maps.fromProperties(properties)).entrySet().stream().filter((value) -> {
         return !EXCLUDED_ENTRIES.contains(value.getKey());
      }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
   }

   private static String getExceptionMessage(Throwable throwable) {
      return throwable.getMessage() == null ? throwable.getClass().getSimpleName() : throwable.getMessage();
   }
}
