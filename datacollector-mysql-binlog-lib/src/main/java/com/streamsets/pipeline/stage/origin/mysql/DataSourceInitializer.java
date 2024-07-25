package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.github.shyiko.mysql.binlog.network.SSLMode;
import com.google.common.base.Throwables;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.lib.jdbc.connection.MySQLConnection;
import com.streamsets.pipeline.stage.origin.mysql.filters.Filter;
import com.streamsets.pipeline.stage.origin.mysql.filters.Filters;
import com.streamsets.pipeline.stage.origin.mysql.filters.IgnoreTableFilter;
import com.streamsets.pipeline.stage.origin.mysql.filters.IncludeTableFilter;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffsetFactory;
import com.streamsets.pipeline.stage.origin.mysql.offset.gtid.BinLogGtidSourceOffsetFactory;
import com.streamsets.pipeline.stage.origin.mysql.offset.position.BinLogPositionSourceOffsetFactory;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.pool.HikariPool;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataSourceInitializer {
   private static final Logger LOG = LoggerFactory.getLogger(MysqlSource.class);
   private static final Pattern MYSQL_PROTO_PREFIX_PATTERN = Pattern.compile("^jdbc:mysql://");
   private static final String FILE_PROTO_PREFIX = "file://";
   private static final int MYSQL_DEFAULT_PORT = 3306;
   private static final List MYSQL_DRIVERS = ImmutableList.of("com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver");
   private final DataSourceConfig dataSourceConfig;
   private final HikariDataSource dataSource;
   private final Filter eventFilter;
   private final SourceOffsetFactory offsetFactory;
   private final List issues;

   public DataSourceInitializer(String connectionPrefix, MySQLConnection connection, String configPrefix, MySQLBinLogConfig config, ConfigIssueFactory configIssueFactory) {
      List issues = new ArrayList();
      this.dataSourceConfig = this.createDataSourceConfig(configPrefix, connection, config, configIssueFactory, issues);
      this.checkConnection(connectionPrefix, config, configIssueFactory, issues);
      this.eventFilter = this.createEventFilter(configPrefix, config, configIssueFactory, issues);
      this.loadDrivers();
      this.dataSource = this.createDataSource(configIssueFactory, issues);
      this.offsetFactory = this.createOffsetFactory(configIssueFactory, issues);
      this.issues = Collections.unmodifiableList(issues);
   }

   private DataSourceConfig createDataSourceConfig(String configPrefix, MySQLConnection connection, MySQLBinLogConfig config, ConfigIssueFactory configIssueFactory, List issues) {
      DataSourceConfig dsc = new DataSourceConfig(null, null, null, 0, false, 0);
      URL url = this.createURL(configPrefix, connection, configIssueFactory, issues);
      if (url != null) {
         dsc = new DataSourceConfig(url.getHost(), connection.username.get(), connection.password.get(), url.getPort() == -1 ? 3306 : url.getPort(), this.isSSLEnabled(url.getQuery()), this.getServerId(config));
      }

      return dsc;
   }

   private URL createURL(String configPrefix, MySQLConnection connection, ConfigIssueFactory configIssueFactory, List issues) {
      URL url = null;
      Matcher matcher = MYSQL_PROTO_PREFIX_PATTERN.matcher(connection.connectionString);
      if (matcher.find()) {
         try {
            url = new URL(matcher.replaceFirst("file://"));
         } catch (MalformedURLException var8) {
            issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.MYSQL.name(), configPrefix + "connectionString", Errors.MYSQL_011, var8.getMessage(), var8));
         }
      } else {
         issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.MYSQL.name(), configPrefix + "connectionString", Errors.MYSQL_011, connection.connectionString));
      }

      return url;
   }

   private boolean isSSLEnabled(String query) {
      String q = (String)Optional.ofNullable(query).orElse("");
      q = q.startsWith("?") ? q.substring(1) : q;
      return Arrays.stream(q.split("&", -1)).anyMatch((p) -> {
         String s = p.toLowerCase();
         return s.equals("usessl") || s.equals("requiressl") || s.equals("usessl=true") || s.equals("requiressl=true");
      });
   }

   private Integer getServerId(MySQLBinLogConfig config) {
      Integer result = null;

      try {
         if (config.serverId != null && !config.serverId.isEmpty()) {
            result = Integer.valueOf(config.serverId);
         }

         return result;
      } catch (NumberFormatException var4) {
         throw new NumberFormatException("Server ID must be numeric");
      }
   }

   private Filter createEventFilter(String configPrefix, MySQLBinLogConfig config, ConfigIssueFactory configIssueFactory, List issues) {
      Filter result = null;
      Filter includeFilter = this.createIncludeFilter(configPrefix, config, configIssueFactory, issues);
      if (includeFilter != null) {
         Filter ignoreFilter = this.createIgnoreFilter(configPrefix, config, configIssueFactory, issues);
         if (ignoreFilter != null) {
            result = includeFilter.and(ignoreFilter);
         }
      }

      return result;
   }

   private Filter createIgnoreFilter(String configPrefix, MySQLBinLogConfig config, ConfigIssueFactory configIssueFactory, List issues) {
      Filter ignoreFilter = null;

      try {
         Filter filter = Filters.PASS;
         if (config.ignoreTables != null && !config.ignoreTables.isEmpty()) {
            String[] var7 = config.ignoreTables.split(",");
            int var8 = var7.length;

            for(int var9 = 0; var9 < var8; ++var9) {
               String table = var7[var9];
               if (!table.isEmpty()) {
                  filter = filter.and(new IgnoreTableFilter(table));
               }
            }
         }

         ignoreFilter = filter;
      } catch (IllegalArgumentException var11) {
         LOG.error("Error creating ignore tables filter: {}", var11.getMessage(), var11);
         issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.ADVANCED.name(), configPrefix + "ignoreTables", Errors.MYSQL_007, var11.getMessage(), var11));
      }

      return ignoreFilter;
   }

   private Filter createIncludeFilter(String configPrefix, MySQLBinLogConfig config, ConfigIssueFactory configIssueFactory, List issues) {
      Filter includeFilter = null;

      try {
         Filter filter = Filters.PASS;
         if (config.includeTables != null && !config.includeTables.isEmpty()) {
            String[] includeTables = config.includeTables.split(",");
            if (includeTables.length > 0) {
               filter = Filters.DISCARD;
               String[] var8 = includeTables;
               int var9 = includeTables.length;

               for(int var10 = 0; var10 < var9; ++var10) {
                  String table = var8[var10];
                  if (!table.isEmpty()) {
                     filter = filter.or(new IncludeTableFilter(table));
                  }
               }
            }
         }

         includeFilter = filter;
      } catch (IllegalArgumentException var12) {
         LOG.error("Error creating include tables filter: {}", var12.getMessage(), var12);
         issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.ADVANCED.name(), configPrefix + "includeTables", Errors.MYSQL_008, var12.getMessage(), var12));
      }

      return includeFilter;
   }

   private HikariDataSource createDataSource(ConfigIssueFactory configIssueFactory, List issues) {
      HikariDataSource result = null;
      HikariConfig hikariConfig = new HikariConfig();
      hikariConfig.setJdbcUrl(String.format("jdbc:mysql://%s:%d", this.dataSourceConfig.hostname, this.dataSourceConfig.port));
      hikariConfig.setUsername(this.dataSourceConfig.username);
      hikariConfig.setPassword(this.dataSourceConfig.password);
      hikariConfig.setReadOnly(true);
      hikariConfig.addDataSourceProperty("useSSL", this.dataSourceConfig.useSSL);

      try {
         result = new HikariDataSource(hikariConfig);
      } catch (HikariPool.PoolInitializationException var6) {
         LOG.error("Error connecting to MySql: {}", var6.getMessage(), var6);
         issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.MYSQL.name(), null, Errors.MYSQL_003, var6.getMessage(), var6));
      }

      return result;
   }

   private SourceOffsetFactory createOffsetFactory(ConfigIssueFactory configIssueFactory, List issues) {
      SourceOffsetFactory result = null;
      if (this.dataSource != null) {
         try {
            boolean gtidEnabled = false;

            try {
               gtidEnabled = "ON".equals(Util.getGlobalVariable(this.dataSource, "gtid_mode"));
            } catch (SQLException var6) {
               throw Throwables.propagate(var6);
            }

            result = gtidEnabled ? new BinLogGtidSourceOffsetFactory() : new BinLogPositionSourceOffsetFactory();
         } catch (HikariPool.PoolInitializationException var7) {
            LOG.error("Error connecting to MySql: {}", var7.getMessage(), var7);
            issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.MYSQL.name(), null, Errors.MYSQL_003, var7.getMessage(), var7));
         }
      }

      return (SourceOffsetFactory)result;
   }

   private void checkConnection(String connectionPrefix, MySQLBinLogConfig config, ConfigIssueFactory configIssueFactory, List issues) {
      BinaryLogClient client = this.createBinaryLogClient();

      try {
         client.setKeepAlive(false);
         client.connect(config.connectTimeout);
      } catch (TimeoutException | IOException var15) {
         LOG.error("Error connecting to MySql binlog: {}", var15.getMessage(), var15);
         issues.add(configIssueFactory.create(MySQLBinLogConnectionGroups.MYSQL.name(), connectionPrefix + "connectionString", Errors.MYSQL_003, var15.getMessage(), var15));
      } finally {
         try {
            client.disconnect();
         } catch (IOException var14) {
            LOG.warn("Error disconnecting from MySql: {}", var14.getMessage(), var14);
         }

      }

   }

   public BinaryLogClientExtended createBinaryLogClient() {
      BinaryLogClientExtended binLogClient = new BinaryLogClientExtended(this.dataSourceConfig.hostname, this.dataSourceConfig.port, this.dataSourceConfig.username, this.dataSourceConfig.password);
      if (this.dataSourceConfig.useSSL) {
         binLogClient.setSSLMode(SSLMode.REQUIRED);
      } else {
         binLogClient.setSSLMode(SSLMode.DISABLED);
      }

      binLogClient.setServerId((long)this.dataSourceConfig.serverId);
      return binLogClient;
   }

   private void loadDrivers() {
      Iterator var1 = MYSQL_DRIVERS.iterator();

      while(var1.hasNext()) {
         String driverName = (String)var1.next();

         try {
            LOG.info("Loading driver: {}", driverName);
            Class.forName(driverName);
            LOG.info("Loaded driver: {}", driverName);
         } catch (ClassNotFoundException var4) {
            LOG.error("Can't load driver: {}", driverName, var4);
         }
      }

   }

   public void destroy() {
      if (this.dataSource != null) {
         this.dataSource.close();
      }

   }

   public DataSourceConfig getDataSourceConfig() {
      return this.dataSourceConfig;
   }

   public HikariDataSource getDataSource() {
      return this.dataSource;
   }

   public Filter getEventFilter() {
      return this.eventFilter;
   }

   public SourceOffsetFactory getOffsetFactory() {
      return this.offsetFactory;
   }

   public List getIssues() {
      return this.issues;
   }
}
