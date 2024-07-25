package com.streamsets.pipeline.lib.jdbc;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Maps;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class HikariPoolConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(HikariPoolConfigBean.class);
   private static final String GENERIC_CONNECTION_STRING_TEMPLATE = "://%s:%d%s";
   private static final String CONF_DRIVERS_LOAD = "com.streamsets.pipeline.stage.jdbc.drivers.load";
   private static final String CONF_DISABLE_SSL = "com.streamsets.pipeline.lib.jdbc.disableSSL";
   private static final boolean CONF_DISABLE_SSL_DEFAULT_VALUE = false;
   private static final int TEN_MINUTES = 600;
   private static final int THIRTY_MINUTES = 1800;
   private static final int THIRTY_SECONDS = 30;
   private static final String DEFAULT_CONNECTION_TIMEOUT_EL = "${30 * SECONDS}";
   private static final String DEFAULT_IDLE_TIMEOUT_EL = "${10 * MINUTES}";
   private static final String DEFAULT_MAX_LIFETIME_EL = "${30 * MINUTES}";
   private static final int MAX_POOL_SIZE_MIN = 1;
   private static final int MIN_IDLE_MIN = 0;
   private static final int CONNECTION_TIMEOUT_MIN = 1;
   private static final int IDLE_TIMEOUT_MIN = 0;
   private static final int MAX_LIFETIME_MIN = 30;
   public static final int MILLISECONDS = 1000;
   public static final int DEFAULT_CONNECTION_TIMEOUT = 30;
   public static final int DEFAULT_IDLE_TIMEOUT = 600;
   public static final int DEFAULT_MAX_LIFETIME = 1800;
   public static final int DEFAULT_MAX_POOL_SIZE = 1;
   public static final int DEFAULT_MIN_IDLE = 1;
   public static final boolean DEFAULT_READ_ONLY = true;
   public static final String HIKARI_BEAN_NAME = "hikariConfigBean.";
   public static final String MAX_POOL_SIZE_NAME = "maximumPoolSize";
   public static final String MIN_IDLE_NAME = "minIdle";
   public static final String CONNECTION_TIMEOUT_NAME = "connectionTimeout";
   public static final String CONNECTION_TIMEOUT_PARAM_NAME = "Connection Timeout (Seconds)";
   public static final String IDLE_TIMEOUT_NAME = "idleTimeout";
   public static final String IDLE_TIMEOUT_PARAM_NAME = "Idle Timeout (Seconds)";
   public static final String MAX_LIFETIME_NAME = "maxLifetime";
   public static final String MAX_LIFETIME_PARAM_NAME = "Max Connection Lifetime (Seconds)";
   public static final String READ_ONLY_NAME = "readOnly";
   private Properties additionalProperties = new Properties();
   private boolean disableSsl;
   private List vendorDrivers;
   private Driver customDriver;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Additional JDBC Configuration Properties",
      description = "Additional properties to pass to the underlying JDBC driver.",
      displayPosition = 999,
      group = "JDBC"
   )
   @ListBeanModel
   public List<ConnectionPropertyBean> driverProperties = new ArrayList();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "JDBC Driver Class Name",
      description = "Class name for pre-JDBC 4 compliant drivers.",
      displayPosition = 10,
      group = "LEGACY"
   )
   public String driverClassName = "";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "Connection Health Test Query",
      description = "Not recommended for JDBC 4 compliant drivers. Runs when a new database connection is established.",
      displayPosition = 20,
      group = "LEGACY"
   )
   public String connectionTestQuery = "";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Maximum Pool Size",
      description = "Maximum number of connections to create to the data source",
      min = 1L,
      defaultValue = "1",
      displayPosition = 10,
      group = "ADVANCED"
   )
   public int maximumPoolSize = 1;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Minimum Idle Connections",
      description = "Minimum number of connections to maintain. It is recommended to set this to the same valueas Maximum Pool Size which effectively creates a fixed connection pool.",
      min = 0L,
      defaultValue = "1",
      displayPosition = 20,
      group = "ADVANCED"
   )
   public int minIdle = 1;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Connection Timeout (Seconds)",
      description = "Maximum time to wait for a connection to become available. Exceeding will cause a pipeline error.",
      min = 1L,
      defaultValue = "${30 * SECONDS}",
      elDefs = {TimeEL.class},
      displayPosition = 30,
      group = "ADVANCED"
   )
   public int connectionTimeout = 30;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Idle Timeout (Seconds)",
      description = "Maximum amount of time that a connection is allowed to sit idle in the pool. Use 0 to opt out of an idle timeout. If set too close to or more than Max Connection Lifetime, the property is ignored.",
      min = 0L,
      defaultValue = "${10 * MINUTES}",
      elDefs = {TimeEL.class},
      displayPosition = 40,
      group = "ADVANCED"
   )
   public int idleTimeout = 600;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Max Connection Lifetime (Seconds)",
      description = "Maximum lifetime of a connection in the pool. When reached, the connection is retired from the pool. The minimum lifetime is 30 seconds, with the exception of 0 to indicate no maximum lifetime; subject to Idle Timeout setting.",
      min = 0L,
      defaultValue = "${30 * MINUTES}",
      elDefs = {TimeEL.class},
      displayPosition = 50,
      group = "ADVANCED"
   )
   public int maxLifetime = 1800;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Auto Commit",
      description = "Whether the connection should have property auto-commit set to true or not.",
      defaultValue = "false",
      displayPosition = 55,
      group = "ADVANCED"
   )
   public boolean autoCommit = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Enforce Read-only Connection",
      description = "Should be set to true whenever possible to avoid unintended writes. Set to false with extreme caution.",
      defaultValue = "true",
      displayPosition = 60,
      group = "ADVANCED"
   )
   public boolean readOnly = true;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "Init Query",
      description = "SQL query that will be executed on all new connections when they are created, before they are added to the connection pool.",
      displayPosition = 80,
      group = "ADVANCED"
   )
   public String initialQuery = "";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Transaction Isolation",
      description = "Transaction isolation that should be used for all database connections.",
      defaultValue = "DEFAULT",
      displayPosition = 70,
      group = "ADVANCED"
   )
   @ValueChooserModel(TransactionIsolationLevelChooserValues.class)
   public TransactionIsolationLevel transactionIsolation;
   private static final String HIKARI_CONFIG_PREFIX = "hikariConfigBean.";
   private static final String DRIVER_CLASSNAME = "hikariConfigBean.driverClassName";

   public HikariPoolConfigBean() {
      this.transactionIsolation = TransactionIsolationLevel.DEFAULT;
   }

   public List validateConfigs(Stage.Context context) {
      List issues = new ArrayList();
      this.ensureJdbcDrivers(context);
      LOG.info("Currently Registered JDBC drivers:");
      Collections.list(DriverManager.getDrivers()).forEach((driver) -> {
         LOG.info("Driver class {} (version {}.{}) from {}", new Object[]{driver.getClass().getName(), driver.getMajorVersion(), driver.getMinorVersion(), this.getClassJarLocation(driver.getClass())});
      });
      this.detectConflictingJDbcDrivers();
      if (this.minIdle > this.maximumPoolSize) {
         issues.add(context.createConfigIssue(Groups.ADVANCED.name(), "hikariConfigBean.minIdle", JdbcInitErrors.JDBC_INIT_08, new Object[]{this.minIdle, this.maximumPoolSize}));
      }

      if (this.maxLifetime != 0 && this.maxLifetime < 30) {
         issues.add(context.createConfigIssue(Groups.ADVANCED.name(), "hikariConfigBean.maxLifetime", JdbcInitErrors.JDBC_INIT_07, new Object[]{"Max Connection Lifetime (Seconds)", this.maxLifetime, 30}));
      }

      if (this.idleTimeout < 0) {
         issues.add(context.createConfigIssue(Groups.ADVANCED.name(), "hikariConfigBean.idleTimeout", JdbcInitErrors.JDBC_INIT_07, new Object[]{"Idle Timeout (Seconds)", this.idleTimeout, 0}));
      }

      if (this.connectionTimeout < 1) {
         issues.add(context.createConfigIssue(Groups.ADVANCED.name(), "hikariConfigBean.connectionTimeout", JdbcInitErrors.JDBC_INIT_07, new Object[]{"Connection Timeout (Seconds)", this.connectionTimeout, 1}));
      }

      if (!this.driverClassName.isEmpty()) {
         try {
            Class.forName(this.driverClassName);
         } catch (ClassNotFoundException var4) {
            LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_03, var4, new Object[]{this.driverClassName, var4.toString()}));
            issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.Groups.LEGACY.name(), "hikariConfigBean.hikariConfigBean.driverClassName", JdbcInitErrors.JDBC_INIT_03, new Object[]{this.driverClassName, var4.toString()}));
         }
      }

      if (!StringUtils.isEmpty(this.driverClassName) && this.customDriver == null) {
         String connectionString = this.getConnectionString();
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_39, new Object[]{this.driverClassName, connectionString}));
         issues.add(context.createConfigIssue(Groups.LEGACY.name(), "hikariConfigBean.hikariConfigBean.driverClassName", JdbcInitErrors.JDBC_INIT_39, new Object[]{this.driverClassName, connectionString}));
      }

      this.disableSsl = context.getConfiguration().get("com.streamsets.pipeline.lib.jdbc.disableSSL", false);
      return issues;
   }

   protected void detectConflictingJDbcDrivers() {
      Map matchingDriversByLocation = new HashMap();
      Map matchingDriversByName = new HashMap();
      this.vendorDrivers = new ArrayList();
      Enumeration drivers = DriverManager.getDrivers();

      while(drivers.hasMoreElements()) {
         Driver driver = (Driver)drivers.nextElement();

         try {
            if (driver.acceptsURL(this.getConnectionString())) {
               ((Set)matchingDriversByLocation.computeIfAbsent(this.getClassJarLocation(driver.getClass()), (x) -> {
                  return new HashSet();
               })).add(driver);
               ((Set)matchingDriversByName.computeIfAbsent(driver.getClass().getName(), (x) -> {
                  return new HashSet();
               })).add(driver);
            }
         } catch (SQLException var8) {
            LOG.debug("Ignored exception while validating if there are conflicting drivers on the classpath", var8);
         }
      }

      if (matchingDriversByLocation.size() > 1) {
         if (StringUtils.isEmpty(this.driverClassName)) {
            DatabaseVendor vendor = DatabaseVendor.forUrl(this.getConnectionString());
            if (vendor == DatabaseVendor.UNKNOWN) {
               LOG.warn("Multiple JDBC Drivers matches JDBC URL, JVM will pick one in non-deterministic way. Configure 'JDBC Driver Class Name' to force JVM to select the intended driver.");
            } else {
               if (vendor.getDrivers().size() > 0) {
                  Iterator var5 = vendor.getDrivers().iterator();

                  while(var5.hasNext()) {
                     String driverName = (String)var5.next();
                     Driver newDriver = this.getClassloaderDriver(driverName, matchingDriversByName);
                     this.vendorDrivers.add(newDriver);
                  }
               }

               LOG.warn("Multiple JDBC Drivers matches JDBC URL, JVM will pick the driver with prioritize flag.");
            }
         } else {
            LOG.warn("Multiple JDBC Drivers matches JDBC URL, stage configured to explicitly use {}", this.driverClassName);
         }
      }

      if (!StringUtils.isEmpty(this.driverClassName)) {
         this.customDriver = this.getClassloaderDriver(this.driverClassName, matchingDriversByName);
      }

   }

   private Driver getClassloaderDriver(String name, Map drivers) {
      Driver driver = null;
      Set matchedDrivers = (Set)drivers.get(name);
      if (matchedDrivers != null) {
         Iterator matchedDriversIterator = matchedDrivers.iterator();
         if (matchedDriversIterator.hasNext()) {
            driver = (Driver)matchedDriversIterator.next();
         }
      } else {
         LOG.warn("Provided Driver not supported : {}", name);
      }

      return driver;
   }

   private String getClassJarLocation(Class klass) {
      return klass.getProtectionDomain().getCodeSource().getLocation().toString();
   }

   protected void ensureJdbcDrivers(Stage.Context context) {
      Set loadedDrivers = new HashSet();
      Collections.list(DriverManager.getDrivers()).forEach((driverx) -> {
         loadedDrivers.add(driverx.getClass().getName());
      });
      LOG.debug("Exploring Service Loader for available JDBC drivers");
      Iterator var3 = ServiceLoader.load(Driver.class).iterator();

      while(var3.hasNext()) {
         Driver driver = (Driver)var3.next();
         if (loadedDrivers.contains(driver.getClass().getName())) {
            LOG.debug("Driver {} already loaded from {}", driver.getClass().getName(), this.getClassJarLocation(driver.getClass()));
         } else {
            LOG.debug("Driver {} wasn't registered, registering now", driver.getClass().getName());

            try {
               DriverManager.registerDriver(driver);
               loadedDrivers.add(driver.getClass().getName());
            } catch (SQLException var8) {
               LOG.error("Explicit registration of {} have failed: {}", new Object[]{driver.getClass().getName(), var8.getMessage(), var8});
            }
         }
      }

      this.loadVendorDriver(loadedDrivers);
      LOG.debug("Loading explicitly configured drivers");
      String explicitDrivers = context.getConfiguration().get("com.streamsets.pipeline.stage.jdbc.drivers.load", "");
      String[] var10 = explicitDrivers.split(",");
      int var5 = var10.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String driver = var10[var6];
         this.ensureJdbcDriverIfNeeded(loadedDrivers, driver);
      }

   }

   protected void loadVendorDriver(Set loadedDrivers) {
      LOG.debug("Loading known JDBC drivers");
      DatabaseVendor[] var2 = DatabaseVendor.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         DatabaseVendor vendor = var2[var4];
         if (vendor.getDrivers() != null) {
            Iterator var6 = vendor.getDrivers().iterator();

            while(var6.hasNext()) {
               String driver = (String)var6.next();
               this.ensureJdbcDriverIfNeeded(loadedDrivers, driver);
            }
         }
      }

   }

   protected void ensureJdbcDriverIfNeeded(Set loadedDrivers, String driver) {
      try {
         Class klass = Class.forName(driver);
         if (loadedDrivers.contains(klass.getName())) {
            LOG.debug("Driver {} already known", driver);
         } else {
            DriverManager.registerDriver((Driver)klass.newInstance());
            loadedDrivers.add(klass.getName());
         }
      } catch (Throwable var4) {
         LOG.debug("Can't pre-load {} ({})", driver, var4.getClass().getSimpleName());
      }

   }

   protected String propertiesToString(Properties properties) {
      return Joiner.on(",").withKeyValueSeparator("=").join((Map)Maps.newHashMap(Maps.fromProperties(properties)).entrySet().stream().filter((value) -> {
         return !((String)value.getKey()).equals("user") && !((String)value.getKey()).equals("password");
      }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
   }

   protected Driver getFirstMatchingDriver(String url, Properties properties) {
      Iterator var3 = this.vendorDrivers.iterator();

      while(var3.hasNext()) {
         Driver driver = (Driver)var3.next();

         try {
            Connection conn = driver.connect(url, properties);

            Driver var6;
            try {
               LOG.debug("Selected driver {} as the first matching driver for connection {} - {}", new Object[]{driver.getClass().getName(), url, this.propertiesToString(properties)});
               var6 = driver;
            } catch (Throwable var9) {
               if (conn != null) {
                  try {
                     conn.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (conn != null) {
               conn.close();
            }

            return var6;
         } catch (SQLException var10) {
            LOG.debug("Driver {} not valid for connection {} - {}. Trying next available driver...", new Object[]{driver.getClass().getName(), url, this.propertiesToString(properties)});
         }
      }

      LOG.debug("No matching drivers found, returning the first available one.");
      return (Driver)this.vendorDrivers.get(0);
   }

   public Properties getDriverProperties() throws StageException {
      Iterator var1 = this.driverProperties.iterator();

      while(var1.hasNext()) {
         ConnectionPropertyBean bean = (ConnectionPropertyBean)var1.next();
         if (!bean.key.isEmpty()) {
            this.additionalProperties.setProperty(bean.key, bean.value.get());
         }
      }

      return this.additionalProperties;
   }

   public void addExtraDriverProperties(Map keyValueProperties) {
      Iterator var2 = keyValueProperties.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry property = (Map.Entry)var2.next();
         this.additionalProperties.setProperty((String)property.getKey(), (String)property.getValue());
      }

   }

   public boolean getDisableSsl() {
      return this.disableSsl;
   }

   public String getConnectionStringTemplate() {
      return this.getConnectionString().split("://")[0].concat("://%s:%d%s");
   }

   public Set getPatterns() {
      List listOfPatterns = new ArrayList();
      listOfPatterns.add(new BasicConnectionString.Pattern("((.)*)", 1, null, 0, 1, 0));
      return ImmutableSet.copyOf(listOfPatterns);
   }

   public ErrorCode getNonBasicUrlErrorCode() {
      return JdbcErrors.JDBC_500;
   }

   public void setAutoCommit(boolean autoCommit) {
      this.autoCommit = autoCommit;
   }

   public boolean isAutoCommit() {
      return this.autoCommit;
   }

   public abstract String getConnectionString();

   public abstract DatabaseVendor getVendor();

   public abstract CredentialValue getUsername();

   public abstract CredentialValue getPassword();

   public abstract boolean useCredentials();

   public void setConnectionString(String connectionString) {
   }

   public Connection getConnection(String url, Properties properties) throws SQLException {
      Connection connection = null;
      if (!StringUtils.isEmpty(this.driverClassName)) {
         connection = this.customDriver.connect(url, properties);
      } else if (!this.vendorDrivers.isEmpty()) {
         connection = this.getFirstMatchingDriver(url, properties).connect(url, properties);
      } else {
         connection = DriverManager.getConnection(url, properties);
      }

      return connection;
   }

   public String getDriverName(String url, Properties properties) throws SQLException {
      String driverName = null;
      this.detectConflictingJDbcDrivers();
      if (!StringUtils.isEmpty(this.driverClassName)) {
         driverName = this.driverClassName;
      } else if (!this.vendorDrivers.isEmpty()) {
         driverName = this.getFirstMatchingDriver(url, properties).getClass().getName();
      }

      return driverName;
   }

   public void removePropertyOnHikariConfigBeanDriverProperty(String keyProperty) {
      this.driverProperties = (List)this.driverProperties.stream().filter((connectionPropertyBean) -> {
         return !connectionPropertyBean.key.equals(keyProperty);
      }).collect(Collectors.toList());
   }

   public ConnectionPropertyBean getConnectionPropertyBeanByKey(String keyProperty) {
      return (ConnectionPropertyBean)this.driverProperties.stream().filter((connectionPropertyBean) -> {
         return connectionPropertyBean.key.equals(keyProperty);
      }).findFirst().orElse(null);
   }

   public int getMaximumPoolSize() {
      return this.maximumPoolSize;
   }
}
