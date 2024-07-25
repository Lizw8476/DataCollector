package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.google.common.base.Joiner;
import com.google.common.collect.Maps;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginSetting;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.ConnectionTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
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
import org.apache.commons.lang3.StringUtils;

public class OracleCDCOriginHikariPoolConfigurationBean {
   private static final String ITEM_DELIMITER = " - ";
   private static final String ENTRY_DELIMITER = ": ";
   private static final String USER_PROPERTY = "user";
   private static final String USERNAME_PROPERTY = "username";
   private static final String PASSWORD_PROPERTY = "password";
   private static final Set EXCLUDED_ENTRIES = new HashSet(Arrays.asList("user", "username", "password"));
   private static final String SYSTEM_SETTING_DRIVERS_LOAD = "com.streamsets.pipeline.stage.jdbc.drivers.load";
   private static final String DRIVER_DELIMITER = ",";
   private List vendorDrivers;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Connection",
      description = "Connection specification model",
      connectionType = "STREAMSETS_ORACLE",
      displayPosition = 0,
      group = "CONNECTION",
      defaultValue = "MANUAL",
      triggeredByValue = {"LOGMINER", "DATABASE"}
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"JDBC", "CREDENTIALS"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public OracleCDCOriginConnectionConfigurationBean connection;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Pluggable Database",
      description = "The pluggable database containing the database. Required for databases with multitenant architecture.",
      displayPosition = 50,
      group = "CONNECTION",
      defaultValue = ""
   )
   public String pluggableDatabase;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Connection Timeout (ms)",
      description = "Maximum time to wait for a connection to become available.",
      displayPosition = 90,
      group = "CONNECTION",
      defaultValue = "${30 * SECONDS * 1000}",
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int connectionTimeout;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      label = "Connection Properties",
      description = "Additional properties to use in the database connection.",
      displayPosition = 100,
      group = "CONNECTION",
      defaultValue = "[]]"
   )
   @ListBeanModel
   public List connectionProperties = new ArrayList();
   private String connectionURL;

   protected AbstractJdbcConnection getConnection() {
      return this.connection;
   }

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      List issues = new ArrayList();
      if (this.connectionSelection.equals("MANUAL")) {
         Map parameters = new HashMap();
         parameters.put(ConnectionTypeValues.Parameters.host.name(), this.connection.connectionHost);
         parameters.put(ConnectionTypeValues.Parameters.port.name(), this.connection.connectionPort);
         parameters.put(ConnectionTypeValues.Parameters.service.name(), this.connection.serviceName);
         parameters.put(ConnectionTypeValues.Parameters.system.name(), this.connection.systemIdentifier);
         parameters.put(ConnectionTypeValues.Parameters.connection.name(), this.connection.tnsConnection);
         parameters.put(ConnectionTypeValues.Parameters.alias.name(), this.connection.tnsAlias);
         parameters.put(ConnectionTypeValues.Parameters.url.name(), this.connection.connectionString);
         this.connectionURL = this.connection.connectionType.url(parameters);
      } else {
         this.connectionURL = this.connection.connectionString;
      }

      this.ensureDrivers(context);

      try {
         this.detectConflictingDrivers();
      } catch (SQLException var5) {
         issues.add(context.createConfigIssue("CONNECTION", OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0001, new Object[0]));
      }

      if (this.connectionSelection.equals("MANUAL")) {
         issues.addAll(this.connection.init(context));
      }

      if (this.pluggableDatabase != null && this.pluggableDatabase.equalsIgnoreCase("cdb$root")) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.CONNECTION.getLabel(), OracleCDCOriginSetting.PLUGGABLE_DATABASE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0024, new Object[0]));
      }

      if (this.pluggableDatabase != null && this.pluggableDatabase.equalsIgnoreCase("pdb$seed")) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.CONNECTION.getLabel(), OracleCDCOriginSetting.PLUGGABLE_DATABASE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0025, new Object[0]));
      }

      if (this.connectionProperties != null) {
         this.connectionProperties.forEach((property) -> {
            issues.addAll(property.init(context));
         });
      }

      return issues;
   }

   public HikariDataSource createDataSource() throws SQLException {
      HikariDataSource dataSource = new HikariDataSource(this.createDataSourceConfiguration());
      return dataSource;
   }

   public HikariConfig createDataSourceConfiguration() throws SQLException {
      HikariConfig hikariConfig = new HikariConfig();
      hikariConfig.setJdbcUrl(this.getConnectionURL());
      if (this.useCredentials()) {
         hikariConfig.setUsername(this.getUsername().get());
         hikariConfig.setPassword(this.getPassword().get());
      }

      hikariConfig.setAutoCommit(false);
      hikariConfig.setReadOnly(false);
      hikariConfig.setMaximumPoolSize(1);
      hikariConfig.setMinimumIdle(1);
      hikariConfig.setConnectionTimeout((long)this.getConnectionTimeout());
      hikariConfig.setIdleTimeout(2147483647L);
      hikariConfig.setMaxLifetime(2147483647L);
      Properties properties = new Properties();
      if (this.useCredentials()) {
         properties.put("user", this.getUsername().get());
         properties.put("password", this.getPassword().get());
         properties.putAll(this.getConnectionProperties());
      }

      String driverName = this.getDriverName(this.getConnectionURL(), properties);
      if (!StringUtils.isEmpty(driverName)) {
         hikariConfig.setDriverClassName(driverName);
      }

      hikariConfig.setDataSourceProperties(this.getConnectionProperties());
      return hikariConfig;
   }

   private void ensureDrivers(Stage.Context context) {
      Set loadedDrivers = new HashSet();
      Collections.list(DriverManager.getDrivers()).forEach((driverx) -> {
         loadedDrivers.add(driverx.getClass().getName());
      });
      LogVault.debug(LogVault.$driver, "Exploring Service Loader for available JDBC 4 drivers");
      Iterator var3 = ServiceLoader.load(Driver.class).iterator();

      while(var3.hasNext()) {
         Driver driver = (Driver)var3.next();
         if (loadedDrivers.contains(driver.getClass().getName())) {
            LogVault.debug((LogVault)LogVault.$driver, (String)"Driver {} already loaded from {}", (Object)driver.getClass().getName(), (Object)this.getClassJarLocation(driver.getClass()));
         } else {
            LogVault.debug((LogVault)LogVault.$driver, (String)"Driver {} wasn't yet registered. Registering it", (Object)driver.getClass().getName());

            try {
               DriverManager.registerDriver(driver);
               loadedDrivers.add(driver.getClass().getName());
            } catch (SQLException var8) {
               LogVault.error(LogVault.$driver, "Explicit registration of driver {} failed: {}", driver.getClass().getName(), DataCollectorErrorResolver.getExceptionMessage(var8), var8);
            }
         }
      }

      this.loadVendorDrivers(loadedDrivers);
      LogVault.debug(LogVault.$driver, "Loading user configured drivers");
      String explicitDrivers = context.getConfiguration().get("com.streamsets.pipeline.stage.jdbc.drivers.load", "");
      String[] var10 = explicitDrivers.split(",");
      int var5 = var10.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String driver = var10[var6];
         this.ensureDriverIfNeeded(loadedDrivers, driver);
      }

      LogVault.info(LogVault.$driver, "Currently Registered JDBC drivers:");
      Collections.list(DriverManager.getDrivers()).forEach((driverx) -> {
         LogVault.info(LogVault.$driver, "Driver class {} (version {}.{}) from {}", driverx.getClass().getName(), driverx.getMajorVersion(), driverx.getMinorVersion(), this.getClassJarLocation(driverx.getClass()));
      });
   }

   private void loadVendorDrivers(Set loadedDrivers) {
      LogVault.debug(LogVault.$driver, "Loading known JDBC drivers");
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
            LogVault.debug((LogVault)LogVault.$driver, (String)"Driver {} already known", (Object)driver);
         } else {
            DriverManager.registerDriver((Driver)clazz.getDeclaredConstructor().newInstance());
            loadedDrivers.add(clazz.getName());
         }
      } catch (Throwable var4) {
         LogVault.debug((LogVault)LogVault.$driver, (String)"Unable to preload driver {}: {}", (Object)driver, (Object)var4.getClass().getSimpleName());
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
               if (driver.acceptsURL(this.getConnectionURL())) {
                  ((Set)matchingDriversByLocation.computeIfAbsent(this.getClassJarLocation(driver.getClass()), (key) -> {
                     return new HashSet();
                  })).add(driver);
                  ((Set)matchingDriversByName.computeIfAbsent(driver.getClass().getName(), (key) -> {
                     return new HashSet();
                  })).add(driver);
               }
            } catch (SQLException var8) {
               LogVault.debug((LogVault)LogVault.$driver, (String)"Ignoring exception while looking for conflicting drivers in the classpath: {}", (Object)this.getConnectionURL(), (Object)var8);
            }
         }

         if (matchingDriversByLocation.size() > 1) {
            DatabaseVendor vendor = DatabaseVendor.forUrl(this.getConnectionURL());
            if (vendor == DatabaseVendor.UNKNOWN) {
               LogVault.warn((LogVault)LogVault.$driver, (String)"Multiple matching JDBC drivers. Connection driver will be picked non-deterministically: {} - {}", (Object)this.getConnectionURL(), (Object)this.mapToString(matchingDriversByLocation));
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

               LogVault.warn((LogVault)LogVault.$driver, (String)"Multiple matching JDBC drivers. Connection prioritized driver will be picked non-deterministically: {} - {}", (Object)this.getConnectionURL(), (Object)this.mapToString(matchingDriversByLocation));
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
               LogVault.debug(LogVault.$driver, "Selected driver {} as the first matching driver for connection {} - {}", driver.getClass().getName(), url, this.driverPropertiesToString(properties));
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
            LogVault.debug(LogVault.$driver, "Driver {} not valid for connection {} - {}. Trying next available driver...", driver.getClass().getName(), url, this.driverPropertiesToString(properties));
         }
      }

      if (matchingDriver == null) {
         if (this.vendorDrivers.isEmpty()) {
            LogVault.debug((LogVault)LogVault.$driver, (String)"No matching driver found. Mo driver available one: {} - {}", (Object)url, (Object)this.driverPropertiesToString(properties));
         } else {
            matchingDriver = (Driver)this.vendorDrivers.get(0);
            LogVault.debug(LogVault.$driver, "No matching driver found. Returning the first available one: {} - {} - {}", ((Driver)this.vendorDrivers.get(0)).getClass().getName(), url, this.driverPropertiesToString(properties));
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
      Iterator var2 = this.connectionProperties.iterator();

      while(var2.hasNext()) {
         OracleCDCOriginConnectionPropertyConfigurationBean property = (OracleCDCOriginConnectionPropertyConfigurationBean)var2.next();
         customConnectionProperties.setProperty(property.key, property.value.get());
      }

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

   public String getConnectionURL() {
      return this.connectionURL;
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.forUrl(this.getConnectionURL());
   }

   public CredentialValue getUsername() {
      return this.connection.username;
   }

   public CredentialValue getPassword() {
      return this.connection.password;
   }

   public boolean useCredentials() {
      return this.connection.useCredentials;
   }

   public int getConnectionTimeout() {
      return this.connectionTimeout;
   }
}
