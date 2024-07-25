package com.streamsets.pipeline.stage.lib;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.snowflake.NamedCredentialValueConfig;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.util.PrivateKeyReader;
import com.streamsets.pipeline.stage.lib.common.snowflake.driver.SnowflakeDriverWrapper;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.util.PropertyElf;
import java.security.PrivateKey;
import java.util.Iterator;
import java.util.Properties;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HikariDataSourceBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(HikariDataSourceBuilder.class);
   private Stage.Context context;
   private SnowflakeConnection connection;
   private String database = null;
   private String warehouse = null;
   private String schemaName = null;
   private boolean upperCaseEntityNames = false;
   private int connectionPoolSize = 0;
   @VisibleForTesting
   public Properties hikariProperties;
   @VisibleForTesting
   public Properties jdbcProperties;
   private Properties extraDriverProperties;

   public HikariDataSourceBuilder setContext(Stage.Context context) {
      this.context = context;
      return this;
   }

   public HikariDataSourceBuilder setSnowflakeConnection(SnowflakeConnection connection) {
      this.connection = connection;
      return this;
   }

   public HikariDataSourceBuilder setDatabase(String database) {
      this.database = database;
      return this;
   }

   public HikariDataSourceBuilder setWarehouse(String warehouse) {
      this.warehouse = warehouse;
      return this;
   }

   public HikariDataSourceBuilder setSchemaName(String schemaName) {
      this.schemaName = schemaName;
      return this;
   }

   public HikariDataSourceBuilder setUpperCaseEntityNames(boolean upperCaseEntityNames) {
      this.upperCaseEntityNames = upperCaseEntityNames;
      return this;
   }

   public HikariDataSourceBuilder setConnectionPoolSize(int connectionPoolSize) {
      this.connectionPoolSize = connectionPoolSize;
      return this;
   }

   @VisibleForTesting
   public void setProperties() {
      this.hikariProperties = new Properties();
      this.jdbcProperties = new Properties();
      this.extraDriverProperties = new Properties();
      Set hikariPropertyNames = ImmutableSet.copyOf(PropertyElf.getPropertyNames(HikariConfig.class));
      Iterator var2 = this.connection.connectionProperties.iterator();

      while(var2.hasNext()) {
         NamedCredentialValueConfig config = (NamedCredentialValueConfig)var2.next();
         if (hikariPropertyNames.contains(config.key)) {
            this.hikariProperties.setProperty(config.key, config.value.get());
         } else {
            this.jdbcProperties.setProperty(config.key, config.value.get());
         }
      }

      this.setAuthenticationProperties(this.connection);
      this.jdbcProperties.setProperty("application", "streamsets");
      if (StringUtils.isNotBlank(this.warehouse)) {
         this.jdbcProperties.setProperty("warehouse", SqlSchemaUtils.getQuotedEntityName(this.warehouse, this.upperCaseEntityNames));
      }

      if (StringUtils.isNotBlank(this.database)) {
         this.jdbcProperties.setProperty("db", SqlSchemaUtils.getQuotedEntityName(this.database, this.upperCaseEntityNames));
      }

      if (StringUtils.isNotBlank(this.schemaName)) {
         this.jdbcProperties.setProperty("schema", SqlSchemaUtils.getQuotedEntityName(this.schemaName, this.upperCaseEntityNames));
      }

      this.hikariProperties.setProperty("driverClassName", "com.streamsets.pipeline.stage.lib.common.snowflake.driver.SnowflakeDriverWrapper");
      this.hikariProperties.setProperty("jdbcUrl", this.connection.getUrlBuilder().getJdbcUrl());
      this.hikariProperties.setProperty("minimumIdle", "1");
      if (this.connectionPoolSize == 0) {
         this.connectionPoolSize = this.context.getRunnerCount();
      }

      this.hikariProperties.setProperty("maximumPoolSize", String.valueOf(this.connectionPoolSize));
   }

   private void setAuthenticationProperties(SnowflakeConnection connection) {
      switch (connection.snowflakeAuthenticationMethod) {
         case CREDENTIALS:
            this.jdbcProperties.setProperty("authenticator", connection.snowflakeAuthenticationMethod.getAuthenticator());
            this.jdbcProperties.setProperty("user", connection.user.get());
            this.jdbcProperties.setProperty("password", connection.password.get());
            break;
         case KEYPAIR:
            this.jdbcProperties.setProperty("authenticator", connection.snowflakeAuthenticationMethod.getAuthenticator());
            this.jdbcProperties.setProperty("user", connection.user.get());
            if (!PrivateKeyReader.isPemFile(connection.privateKeyPemPath.get())) {
               throw new StageException(Errors.SNOWFLAKE_44, new Object[0]);
            }

            this.jdbcProperties.setProperty("private_key_file", connection.privateKeyPemPath.get());
            if (StringUtils.isNotBlank(connection.privateKeyPassword.get())) {
               this.jdbcProperties.setProperty("private_key_file_pwd", connection.privateKeyPassword.get());
            }
            break;
         case KEYPAIR_CONTENT:
            this.jdbcProperties.setProperty("authenticator", connection.snowflakeAuthenticationMethod.getAuthenticator());
            this.jdbcProperties.setProperty("user", connection.user.get());

            PrivateKey privateKey;
            try {
               privateKey = PrivateKeyReader.get(connection.privateKeyPemContent.get(), connection.privateKeyPassword.get());
            } catch (Exception var5) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_45, var5, new Object[]{errorInformation}));
               throw new StageException(Errors.SNOWFLAKE_45, new Object[]{errorInformation, var5});
            }

            this.extraDriverProperties.put("privateKey", privateKey);
            break;
         case OAUTH:
            this.jdbcProperties.setProperty("authenticator", connection.snowflakeAuthenticationMethod.getAuthenticator());
            this.jdbcProperties.setProperty("user", connection.user.get());
         case NONE:
            break;
         default:
            throw new StageException(Errors.SNOWFLAKE_80, new Object[]{connection.snowflakeAuthenticationMethod});
      }

      if (connection.customSnowflakeRole != null && StringUtils.isNotEmpty(connection.customSnowflakeRole.get())) {
         String roleProperty = (String)this.jdbcProperties.get("role");
         if (roleProperty != null && !roleProperty.equals(connection.customSnowflakeRole.get())) {
            throw new StageException(Errors.SNOWFLAKE_68, new Object[0]);
         }

         this.jdbcProperties.setProperty("role", connection.customSnowflakeRole.get());
      }

   }

   private void setThreadLocalProperties() {
      SnowflakeDriverWrapper.setExtraProperties(this.extraDriverProperties);
   }

   public SnowflakeDataSource build() {
      this.setProperties();
      this.setThreadLocalProperties();
      HikariConfig hikariConfig = new HikariConfig(this.hikariProperties);
      hikariConfig.setDataSourceProperties(this.jdbcProperties);
      SnowflakeDataSource dataSource = new SnowflakeDataSource(hikariConfig, this.context, this.connection);
      dataSource.init();
      return dataSource;
   }
}
