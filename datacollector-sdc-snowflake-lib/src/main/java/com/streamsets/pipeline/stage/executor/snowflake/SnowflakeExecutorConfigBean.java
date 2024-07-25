package com.streamsets.pipeline.stage.executor.snowflake;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.connection.snowflake.utils.ConnectionConfigurationChooser;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.stage.executor.jdbc.JdbcQueryExecutorConfig;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.HikariDataSourceBuilder;
import com.streamsets.pipeline.stage.lib.SnowflakeDataSource;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeExecutorConfigBean extends JdbcQueryExecutorConfig {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeExecutorConfigBean.class);
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SNOWFLAKE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String snowflakeConnectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"DESTINATION"},
      dependencies = {@Dependency(
   configName = "snowflakeConnectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public SnowflakeConnection snowflakeConnection;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Connection Pool Size",
      description = "When set to 0, uses 1 for single-threaded pipelines. For multithreaded pipelines, matches the max number of threads specified in the origin.",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 1L,
      max = 100L,
      displayPosition = 120,
      group = "DESTINATION"
   )
   public int connectionPoolSize = 1;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Override Warehouse",
      displayPosition = 10,
      group = "QUERIES",
      dependencies = {@Dependency(
   configName = "snowflakeConnectionSelection",
   triggeredByValues = {"MANUAL"},
   matchValues = false
)}
   )
   public String warehouse;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.LIST,
      mode = Mode.SQL,
      label = "SQL Queries",
      description = "SQL queries to execute for each event record",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      displayPosition = 20,
      group = "QUERIES"
   )
   public List queries;
   private static final String QUERIES_VARIABLE_NAME = "queries";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Query Submission",
      description = "Determines how queries are submitted",
      displayPosition = 25,
      group = "QUERIES",
      defaultValue = "CONSECUTIVE"
   )
   @ValueChooserModel(QueryModeChooserValues.class)
   public QueryMode queryMode;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.BOOLEAN,
      label = "Include Query Result Count in Events",
      description = "Includes the number of rows impacted by a query in generated event records",
      defaultValue = "false",
      displayPosition = 40,
      group = "QUERIES"
   )
   public boolean queryResultCount;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Batch Commit",
      description = "Commit changes to the database after each batch",
      defaultValue = "false",
      displayPosition = 52,
      group = "ADVANCED"
   )
   public boolean batchCommit;
   private SnowflakeDataSource dataSource;
   private boolean isParallel;
   @VisibleForTesting
   protected ConnectionConfigurationChooser configChooser;

   public SnowflakeExecutorConfigBean() {
      this.queryMode = QueryMode.CONSECUTIVE;
      this.queryResultCount = false;
      this.batchCommit = false;
      this.isParallel = false;
   }

   public String getWarehouse() {
      return this.configChooser.getWarehouse(this.warehouse);
   }

   public void init(Stage.Context context, List issues) {
      issues.addAll(this.getHikariConfigBean().validateConfigs(context));
      this.configChooser = this.snowflakeConnection.getConnectionConfigurationChooser(this.snowflakeConnectionSelection);
      HikariDataSourceBuilder dataSourceBuilder = new HikariDataSourceBuilder();

      String configNameWarehouse;
      try {
         LOG.debug("Creating data source to connect to Snowflake");
         this.dataSource = dataSourceBuilder.setContext(context).setSnowflakeConnection(this.snowflakeConnection).setWarehouse(this.getWarehouse()).setConnectionPoolSize(this.connectionPoolSize).build();
      } catch (Exception var10) {
         configNameWarehouse = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_11, var10, new Object[]{configNameWarehouse}));
         issues.add(context.createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_11, new Object[]{configNameWarehouse}));
      }

      if (issues.isEmpty()) {
         String configGroup = (String)this.configChooser.valueOrConnectionValue("QUERIES", "DESTINATION");
         configNameWarehouse = (String)this.configChooser.valueOrConnectionValue("config.warehouse", "config.snowflakeConnection.warehouse");

         try {
            Connection conn = this.dataSource.getConnection();

            try {
               if (StringUtils.isNotBlank(this.getWarehouse())) {
                  ConfigIssue issue = SqlUtils.checkEntity(context, configGroup, configNameWarehouse, conn, "describe warehouse " + this.getWarehouse());
                  if (issue != null) {
                     issues.add(issue);
                  }
               }
            } catch (Throwable var11) {
               if (conn != null) {
                  try {
                     conn.close();
                  } catch (Throwable var9) {
                     var11.addSuppressed(var9);
                  }
               }

               throw var11;
            }

            if (conn != null) {
               conn.close();
            }
         } catch (SQLException var12) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_17, var12, new Object[]{errorInformation}));
            issues.add(context.createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_17, new Object[]{errorInformation}));
         }
      }

      if (this.queryMode == QueryMode.PARALLEL) {
         this.isParallel = true;
      }

   }

   public void destroy() {
      if (this.dataSource != null && !this.dataSource.isClosed()) {
         this.dataSource.close();
      }

   }

   public Connection getConnection() throws SQLException {
      return this.dataSource.getConnection();
   }

   protected void addDriverAdditionalProperties() {
      this.getHikariConfigBean().addExtraDriverProperties(new HashMap());
   }

   protected void overrideDefaultValues() {
      this.getHikariConfigBean().setAutoCommit(true);
   }

   public List getQueries() {
      return this.queries;
   }

   public boolean isBatchCommit() {
      return this.batchCommit;
   }

   public void setBatchCommit(boolean batchCommit) {
      this.batchCommit = batchCommit;
   }

   public HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   public boolean isParallel() {
      return this.isParallel;
   }
}
