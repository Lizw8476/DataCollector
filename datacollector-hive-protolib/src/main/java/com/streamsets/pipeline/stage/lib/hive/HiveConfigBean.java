package com.streamsets.pipeline.stage.lib.hive;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.hive.HiveConnection;
import java.sql.Connection;
import java.util.List;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.security.UserGroupInformation;

public class HiveConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_HIVE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "HIVE",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public HiveConnection connection;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Max Cache Size (entries)",
      description = "Configures the cache size for storing table related information. Use -1 for unlimited number of table entries in the cache.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public long maxCacheSize = -1L;
   private HiveConnectionManager connectionManager;

   public HiveConnectionManager getConnectionManager() {
      return this.connectionManager;
   }

   public Configuration getConfiguration() {
      return this.connectionManager != null ? this.connectionManager.getConfiguration() : null;
   }

   public Connection getHiveConnection() throws StageException {
      return this.connectionManager != null ? this.connectionManager.getOrCreateConnection(this.connection.getHiveJDBCUrl(), this.connection.driverProperties) : null;
   }

   public UserGroupInformation getUgi() {
      return this.connectionManager != null ? this.connectionManager.getUgi() : null;
   }

   public String getHiveJDBCUrl() {
      return this.connection.getHiveJDBCUrl();
   }

   public void setHiveJDBCUrl(String hiveJdbcUrl) {
      if (this.connection == null) {
         this.connection = new HiveConnection();
      }

      this.connection.setHiveJDBCUrl(hiveJdbcUrl);
   }

   public void init(Stage.Context context, String prefix, List issues) {
      if (this.connectionManager == null) {
         this.connectionManager = new HiveConnectionManager();
      }

      this.connectionManager.init(this.connection, context, prefix, issues);
   }

   public void destroy() {
      if (this.connectionManager != null) {
         this.connectionManager.destroy();
      }

   }

   @VisibleForTesting
   boolean validateHiveImpersonation(Stage.Context context, String prefix, List issues) {
      if (this.connectionManager == null) {
         this.connectionManager = new HiveConnectionManager();
      }

      return this.connectionManager.validateHiveImpersonation(this.connection, context, prefix, issues);
   }
}
