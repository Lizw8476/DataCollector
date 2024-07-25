package com.streamsets.pipeline.stage.executor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.BrandedHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.common.deltalake.DatabricksDeltaLakeConnection;

public class DatabricksHikariPoolConfigBean extends BrandedHikariPoolConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_DATABRICKS_DELTA_LAKE",
      defaultValue = "MANUAL",
      label = "Connection",
      displayPosition = -500,
      group = "JDBC"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"JDBC"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public DatabricksDeltaLakeConnection connection;

   public String getConnectionString() {
      return this.connection.connectionString;
   }

   public boolean useCredentials() {
      return !this.connection.password.get().isEmpty();
   }

   public CredentialValue getUsername() {
      return () -> {
         return "token";
      };
   }

   public CredentialValue getPassword() {
      return this.connection.password;
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.forUrl(this.connection.connectionString);
   }
}
