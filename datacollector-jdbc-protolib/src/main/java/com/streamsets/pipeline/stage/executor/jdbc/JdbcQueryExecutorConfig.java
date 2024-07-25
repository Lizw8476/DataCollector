package com.streamsets.pipeline.stage.executor.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcQueryExecutorConfig {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcQueryExecutorConfig.class);
   private static final String CONNECTION_STRING_PATH = "config.hikariConfigBean.connection.connectionString";
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.LIST,
      mode = Mode.SQL,
      label = "SQL Queries",
      description = "SQL queries to execute for each incoming record.",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      displayPosition = 20,
      group = "JDBC"
   )
   public List queries;
   private static final String QUERIES_VARIABLE_NAME = "queries";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.BOOLEAN,
      label = "Include Query Result Count in Events",
      description = "Include the number of rows impacted by a query in generated event records.",
      defaultValue = "false",
      displayPosition = 40,
      group = "JDBC"
   )
   public boolean queryResultCount = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Batch Commit",
      description = "Commit changes to database after each batch.",
      defaultValue = "true",
      displayPosition = 52,
      group = "ADVANCED"
   )
   public boolean batchCommit = true;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Enable Parallel Queries",
      description = "Execute multiple queries simultaneously.  Within a batch, there can be up to three phases. Records are reordered to process all inserts first, all updates second (in original order), and all deletes last.",
      displayPosition = 25,
      group = "ADVANCED"
   )
   public boolean isParallel = false;
   private HikariDataSource dataSource = null;
   private ErrorCodeRetriever errorCodeRetriever;

   public String getQueriesVariableName() {
      return "queries";
   }

   public void init(Stage.Context context, List issues) {
      this.overrideDefaultValues();
      issues.addAll(this.getHikariConfigBean().validateConfigs(context));
      this.addDriverAdditionalProperties();
      if (issues.isEmpty()) {
         try {
            JdbcUtil jdbcUtil = new JdbcUtil(this.errorCodeRetriever);
            this.dataSource = jdbcUtil.createDataSourceForRead(this.getHikariConfigBean());
         } catch (StageException var4) {
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "config.hikariConfigBean.connection.connectionString", var4.getErrorCode(), var4.getParams()));
         }
      }

      this.defineErrorCodeRetriever();
   }

   public void defineErrorCodeRetriever() {
      this.setErrorCodeRetriever(GenericSQLErrorCodeRetriever.getInstance());
   }

   public void setErrorCodeRetriever(ErrorCodeRetriever errorCodeRetriever) {
      this.errorCodeRetriever = errorCodeRetriever;
   }

   public ErrorCodeRetriever getErrorCodeRetriever() {
      return this.errorCodeRetriever;
   }

   public void destroy() {
      if (this.dataSource != null) {
         this.dataSource.close();
      }

   }

   public Connection getConnection() throws SQLException {
      return this.dataSource != null ? this.dataSource.getConnection() : null;
   }

   protected void addDriverAdditionalProperties() {
      this.getHikariConfigBean().addExtraDriverProperties(new HashMap());
   }

   protected void overrideDefaultValues() {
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
