package com.streamsets.pipeline.stage.config;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.connx.ConnxConnection;
import java.util.List;
import java.util.Properties;

public class ConnxHikariPoolConfigBean extends HikariPoolConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_CONNX",
      defaultValue = "MANUAL",
      label = "Connection",
      description = "Connection specification model",
      group = "JDBC",
      displayPosition = 1
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ConnxConnection connection;
   private Properties sslProperties;

   protected ConnxConnection getConnection() {
      return this.connection;
   }

   @VisibleForTesting
   Properties getSslProperties() {
      return this.sslProperties;
   }

   @VisibleForTesting
   List superValidateConfigs(Stage.Context context) {
      return super.validateConfigs(context);
   }

   public List validateConfigs(Stage.Context context) {
      List issues = this.superValidateConfigs(context);
      this.sslProperties = new Properties();
      this.sslProperties.setProperty("ssl", String.valueOf(this.useSSL()));
      return issues;
   }

   public Properties getDriverProperties() throws StageException {
      Properties properties = super.getDriverProperties();
      properties.putAll(this.sslProperties);
      return properties;
   }

   public String getConnectionString() {
      return this.connection.getConnectionString();
   }

   public String getConnectionStringTemplate() {
      ConnxConnection var10000 = this.connection;
      return "jdbc:connx:DD=%s;Gateway=%s;Port=%s";
   }

   public ErrorCode getNonBasicUrlErrorCode() {
      return Errors.CONNX_00;
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.CONNX;
   }

   public CredentialValue getUsername() {
      return this.getConnection().getUsername();
   }

   public CredentialValue getPassword() {
      return this.getConnection().getPassword();
   }

   public boolean useCredentials() {
      return this.getConnection().useCredentials();
   }

   public boolean useSSL() {
      return this.getConnection().useSSL();
   }
}
