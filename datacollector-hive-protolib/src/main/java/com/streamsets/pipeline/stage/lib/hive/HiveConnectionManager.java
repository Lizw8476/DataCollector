package com.streamsets.pipeline.stage.lib.hive;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.hive.ConnectionPropertyBean;
import com.streamsets.pipeline.stage.common.hive.HiveConnection;
import com.streamsets.pipeline.stage.common.hive.HiveConnectionGroups;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveConnectionException;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.security.UserGroupInformation.AuthenticationMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HiveConnectionManager {
   private static final Logger LOG = LoggerFactory.getLogger(HiveConnectionManager.class);
   private static final String KERBEROS_JDBC_REGEX = "jdbc:.*;principal=.*@.*";
   private static final String HIVE_CONNECTION = "connection";
   private static final String HIVE_JDBC_URL = "hiveJDBCUrl";
   private static final String HIVE_JDBC_DRIVER = "hiveJDBCDriver";
   private static final String CONF_DIR = "confDir";
   private static final String APACHE_HIVE_JDBC_DRIVER = "org.apache.hive.jdbc.HiveDriver";
   private static final String CLOUDERA_HIVE_JDBC_DRIVER = "com.cloudera.hive.jdbc4.HS2Driver";
   private static final String HIVE_PROXY_USER_KEY = "hive.server2.proxy.user";
   private static final String DELEGATION_UID_KEY = "DelegationUID";
   private static final String PROPERTY_SEPARATOR = ";";
   private static final String PROPERTY_KEY_VALUE_SEPARATOR = "=";
   private static final String IMPERSONATE_CURRENT_USER_KEY = "com.streamsets.pipeline.stage.hive.impersonate.current.user";
   private static final Joiner JOINER = Joiner.on(".");
   private Configuration configuration;
   private UserGroupInformation loginUgi;
   private Connection hiveConnection;

   public Configuration getConfiguration() {
      return this.configuration;
   }

   public UserGroupInformation getUgi() {
      return this.loginUgi;
   }

   public Connection getOrCreateConnection(String hiveJDBCUrl, List driverProperties) throws HiveConnectionException {
      if (this.isHiveConnectionStale()) {
         LOG.info("Connection to Hive become stale, closing and reconnecting.");
         this.destroy();
         this.hiveConnection = getNewConnection(hiveJDBCUrl, this.loginUgi, driverProperties);
      }

      return this.hiveConnection;
   }

   public boolean isHiveConnectionStale() {
      try {
         return (Boolean)this.loginUgi.doAs(() -> {
            if (this.hiveConnection == null) {
               return true;
            } else {
               Statement stmt = this.hiveConnection.createStatement();

               Boolean var3;
               label73: {
                  try {
                     label74: {
                        ResultSet rs = stmt.executeQuery("select 1");

                        label75: {
                           try {
                              rs.next();
                              if (rs.getInt(1) == 1) {
                                 var3 = false;
                                 break label75;
                              }
                           } catch (Throwable var7) {
                              if (rs != null) {
                                 try {
                                    rs.close();
                                 } catch (Throwable var6) {
                                    var7.addSuppressed(var6);
                                 }
                              }

                              throw var7;
                           }

                           if (rs != null) {
                              rs.close();
                           }
                           break label74;
                        }

                        if (rs != null) {
                           rs.close();
                        }
                        break label73;
                     }
                  } catch (Throwable var8) {
                     if (stmt != null) {
                        try {
                           stmt.close();
                        } catch (Throwable var5) {
                           var8.addSuppressed(var5);
                        }
                     }

                     throw var8;
                  }

                  if (stmt != null) {
                     stmt.close();
                  }

                  return true;
               }

               if (stmt != null) {
                  stmt.close();
               }

               return var3;
            }
         });
      } catch (Exception var2) {
         LOG.debug("Can't determine if connection to Hive is still valid", var2);
         return true;
      }
   }

   public void destroy() {
      if (this.hiveConnection != null) {
         try {
            this.hiveConnection.close();
         } catch (Exception var2) {
            LOG.error("Error with closing Hive Connection", var2);
         }
      }

   }

   public void init(HiveConnection connection, Stage.Context context, String prefix, List issues) {
      try {
         this.configuration = prepareConnectionConfiguration(connection, context);
         this.loginUgi = getLoginUgi(this.configuration, connection.getHiveJDBCUrl());
         if (!this.validateHiveImpersonation(connection, context, prefix, issues)) {
            return;
         }

         this.validateAuthMethod(connection.getHiveJDBCUrl(), context, prefix, issues);
         this.hiveConnection = this.getOrCreateConnection(connection.getHiveJDBCUrl(), connection.driverProperties);
      } catch (HiveConnectionException var6) {
         issues.add(context.createConfigIssue(HiveConnectionGroups.HIVE.name(), JOINER.join(prefix, "connection", new Object[]{var6.getObjectName()}), var6.getErrorCode(), var6.getParams()));
      } catch (Exception var7) {
         LOG.info("Validation Error: " + var7.getMessage(), var7);
         issues.add(context.createConfigIssue(HiveConnectionGroups.HIVE.name(), JOINER.join(prefix, "connection", new Object[0]), Errors.HIVE_01, new Object[]{"Exception in configuring HDFS", var7.getMessage()}));
      }

   }

   private static Configuration prepareConnectionConfiguration(HiveConnection connection, Stage.Context context) throws HiveConnectionException {
      loadJDBCDriver(connection.hiveJDBCDriver);
      File hiveConfDir = getHiveConfigDir(connection.confDir, context);
      Configuration configuration = new Configuration();
      validateConfigFile("core-site.xml", connection.confDir, hiveConfDir, configuration);
      validateConfigFile("hdfs-site.xml", connection.confDir, hiveConfDir, configuration);
      validateConfigFile("hive-site.xml", connection.confDir, hiveConfDir, configuration);
      Iterator var4 = connection.additionalConfigProperties.iterator();

      while(var4.hasNext()) {
         ConnectionPropertyBean entry = (ConnectionPropertyBean)var4.next();
         configuration.set(entry.property, entry.value.get());
      }

      setCredentials(connection);
      return configuration;
   }

   private static File getHiveConfigDir(String confDir, Stage.Context context) throws HiveConnectionException {
      File hiveConfDir = new File(confDir);
      if (!hiveConfDir.isAbsolute()) {
         hiveConfDir = (new File(context.getResourcesDirectory(), confDir)).getAbsoluteFile();
      }

      if (!hiveConfDir.exists()) {
         throw new HiveConnectionException(Errors.HIVE_07, "confDir", new Object[]{confDir});
      } else {
         return hiveConfDir;
      }
   }

   private static void validateConfigFile(String fileName, String hiveConfDirString, File hiveConfDir, Configuration conf) throws HiveConnectionException {
      File confFile = new File(hiveConfDir.getAbsolutePath(), fileName);
      if (!confFile.exists()) {
         throw new HiveConnectionException(Errors.HIVE_06, "confDir", new Object[]{confFile.getName(), hiveConfDirString});
      } else {
         conf.addResource(new Path(confFile.getAbsolutePath()));
      }
   }

   private static UserGroupInformation getLoginUgi(Configuration configuration, String hiveJDBCUrl) throws HiveConnectionException {
      try {
         return HadoopSecurityUtil.getLoginUser(configuration);
      } catch (Exception var3) {
         LOG.error("Failed to connect to Hive with JDBC URL:" + hiveJDBCUrl, var3);
         throw new HiveConnectionException(Errors.HIVE_22, "hiveJDBCUrl", new Object[]{hiveJDBCUrl, var3.getMessage()});
      }
   }

   private static void loadJDBCDriver(String hiveJDBCDriver) throws HiveConnectionException {
      try {
         Class.forName(hiveJDBCDriver);
      } catch (ClassNotFoundException var2) {
         throw new HiveConnectionException(Errors.HIVE_15, "hiveJDBCDriver", new Object[]{hiveJDBCDriver});
      }
   }

   private static void setCredentials(HiveConnection connection) {
      if (connection.useCredentials) {
         ConnectionPropertyBean userBean = new ConnectionPropertyBean();
         userBean.property = "user";
         userBean.value = connection.username;
         connection.driverProperties.add(userBean);
         ConnectionPropertyBean passwordBean = new ConnectionPropertyBean();
         passwordBean.property = "password";
         passwordBean.value = connection.password;
         connection.driverProperties.add(passwordBean);
      }

   }

   private Map getDriverNamesToProperty() {
      Map driverNameToProperty = new HashMap();
      driverNameToProperty.put("org.apache.hive.jdbc.HiveDriver", "hive.server2.proxy.user");
      driverNameToProperty.put("com.cloudera.hive.jdbc4.HS2Driver", "DelegationUID");
      return driverNameToProperty;
   }

   boolean validateHiveImpersonation(HiveConnection connection, Stage.Context context, String prefix, List issues) {
      boolean useCurrentUser = context.getConfiguration().get("com.streamsets.pipeline.stage.hive.impersonate.current.user", false);
      if (useCurrentUser) {
         if (connection.getHiveJDBCUrl().contains("hive.server2.proxy.user") || connection.getHiveJDBCUrl().contains("DelegationUID")) {
            LOG.error("Current user impersonation is enabled. Hive proxy user property in the JDBC URL {} is not required", connection.getHiveJDBCUrl());
            issues.add(context.createConfigIssue(HiveConnectionGroups.HIVE.name(), JOINER.join(prefix, "connection", new Object[]{"hiveJDBCUrl"}), Errors.HIVE_42, new Object[]{connection.getHiveJDBCUrl()}));
            return false;
         }

         connection.setHiveJDBCUrl(connection.getHiveJDBCUrl() + ";" + (String)this.getDriverNamesToProperty().getOrDefault(connection.hiveJDBCDriver, "hive.server2.proxy.user") + "=" + context.getUserContext().getAliasName());
      }

      return true;
   }

   private void validateAuthMethod(String hiveJDBCUrl, Stage.Context context, String prefix, List issues) {
      if (hiveJDBCUrl.matches("jdbc:.*;principal=.*@.*")) {
         LOG.info("Authentication: Kerberos");
         if (this.loginUgi.getAuthenticationMethod() != AuthenticationMethod.KERBEROS) {
            issues.add(context.createConfigIssue(HiveConnectionGroups.HIVE.name(), JOINER.join(prefix, "connection", new Object[]{"hiveJDBCUrl"}), Errors.HIVE_38, new Object[]{this.loginUgi.getAuthenticationMethod(), AuthenticationMethod.KERBEROS}));
         }
      } else {
         LOG.info("Authentication: Simple");
         this.configuration.set("hadoop.security.authentication", AuthenticationMethod.SIMPLE.name());
      }

   }

   private static Connection getNewConnection(String jdbcUrl, UserGroupInformation loginUgi, List driverProperties) throws HiveConnectionException {
      Properties resolvedDriverProperties = new Properties();
      Iterator var4 = driverProperties.iterator();

      while(var4.hasNext()) {
         ConnectionPropertyBean bean = (ConnectionPropertyBean)var4.next();
         if (!bean.property.isEmpty()) {
            resolvedDriverProperties.setProperty(bean.property, bean.value.get());
         }
      }

      try {
         return (Connection)loginUgi.doAs(() -> {
            return DriverManager.getConnection(jdbcUrl, resolvedDriverProperties);
         });
      } catch (Exception var6) {
         LOG.error(Utils.format("Error Connecting to Hive Database with URL {}", new Object[]{jdbcUrl}), var6);
         throw new HiveConnectionException(Errors.HIVE_22, "hiveJDBCUrl", new Object[]{HiveMetastoreUtil.jdbcUrlSafeForUser(jdbcUrl), var6.getMessage()});
      }
   }
}
