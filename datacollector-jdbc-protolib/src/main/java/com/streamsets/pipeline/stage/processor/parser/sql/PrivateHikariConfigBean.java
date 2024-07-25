package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.SimpleBrandedHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.TransactionIsolationLevel;
import com.streamsets.pipeline.lib.jdbc.connection.OracleConnection;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import java.util.ArrayList;
import java.util.List;

public class PrivateHikariConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ORACLE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#1",
      displayPosition = -500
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
   public OracleConnection connection;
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
   public List driverProperties = new ArrayList();
   private SimpleBrandedHikariPoolConfigBean underlying;

   protected AbstractJdbcConnection getConnection() {
      return this.connection;
   }

   public HikariPoolConfigBean getUnderlying() {
      return this.underlying;
   }

   public List init(Stage.Context context) {
      this.underlying = new SimpleBrandedHikariPoolConfigBean();
      this.underlying.connectionString = this.getConnection().connectionString;
      this.underlying.useCredentials = this.getConnection().useCredentials;
      this.underlying.username = this.getConnection().username;
      this.underlying.password = this.getConnection().password;
      this.underlying.driverProperties = this.driverProperties;
      this.underlying.readOnly = true;
      this.underlying.setAutoCommit(true);
      this.underlying.connectionTimeout = 30;
      this.underlying.idleTimeout = 600;
      this.underlying.maxLifetime = 1800;
      this.underlying.minIdle = 1;
      this.underlying.maximumPoolSize = 1;
      this.underlying.connectionTestQuery = this.underlying.initialQuery = "select 1 from dual";
      this.underlying.transactionIsolation = TransactionIsolationLevel.DEFAULT;
      return this.underlying.validateConfigs(context);
   }
}
