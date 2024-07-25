package com.streamsets.pipeline.stage.teradata.lib;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.connection.TeradataConnection;
import com.streamsets.stage.config.definitions.NamedCredentialValueConfig;
import com.streamsets.stage.config.utils.RecoverableDataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.util.PropertyElf;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class HikariDataSourceBuilder {
   private Stage.Context context;
   private String connectionString;
   private TeradataConnection connection;
   private List connectionProperties;
   private int connectionPoolSize = 0;
   @VisibleForTesting
   public Properties hikariProperties;
   @VisibleForTesting
   public Properties jdbcProperties;

   public HikariDataSourceBuilder setContext(Stage.Context context) {
      this.context = context;
      return this;
   }

   public HikariDataSourceBuilder setConnectionString(String connectionString) {
      this.connectionString = connectionString;
      return this;
   }

   public HikariDataSourceBuilder setTeradataConnection(TeradataConnection connection) {
      this.connection = connection;
      return this;
   }

   public HikariDataSourceBuilder setConnectionProperties(List connectionProperties) {
      this.connectionProperties = connectionProperties;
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
      Set hikariPropertyNames = ImmutableSet.copyOf(PropertyElf.getPropertyNames(HikariConfig.class));
      Iterator var2 = this.connectionProperties.iterator();

      while(var2.hasNext()) {
         NamedCredentialValueConfig config = (NamedCredentialValueConfig)var2.next();
         if (hikariPropertyNames.contains(config.key)) {
            this.hikariProperties.setProperty(config.key, config.value.get());
         } else if (!StringUtils.isEmpty(config.key)) {
            this.jdbcProperties.setProperty(config.key, config.value.get());
         }
      }

      this.setAuthenticationProperties(this.connection);
      this.hikariProperties.setProperty("driverClassName", "com.streamsets.pipeline.stage.teradata.lib.TeraDriverWrapper");
      this.hikariProperties.setProperty("jdbcUrl", this.connectionString);
      this.hikariProperties.setProperty("minimumIdle", "1");
      if (this.connectionPoolSize == 0) {
         this.connectionPoolSize = this.context.getRunnerCount();
      }

      this.hikariProperties.setProperty("maximumPoolSize", String.valueOf(this.connectionPoolSize));
   }

   private void setAuthenticationProperties(TeradataConnection connection) {
      this.jdbcProperties.setProperty("user", connection.username.get());
      this.jdbcProperties.setProperty("password", connection.password.get());
   }

   public RecoverableDataSource build() {
      this.setProperties();
      HikariConfig hikariConfig = new HikariConfig(this.hikariProperties);
      hikariConfig.setDataSourceProperties(this.jdbcProperties);
      RecoverableDataSource dataSource = new RecoverableDataSource(hikariConfig, this.context);
      dataSource.init();
      return dataSource;
   }
}
