package com.streamsets.pipeline.stage.executor;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.stage.executor.jdbc.JdbcQueryDExecutor;
import com.streamsets.pipeline.stage.executor.jdbc.JdbcQueryExecutorConfig;

@StageDef(
   version = 5,
   label = "Databricks Query",
   description = "Executes Spark SQL queries on Databricks",
   upgraderDef = "upgrader/DatabricksQueryDExecutor.yaml",
   icon = "databricks.png",
   producesEvents = true,
   onlineHelpRefUrl = "index.html?contextID=task_hyk_znj_xjb",
   tags = {"Query", "Databricks"}
)
@GenerateResourceBundle
@HideConfigs({"config.hikariConfigBean.readOnly", "config.hikariConfigBean.autoCommit", "config.hikariConfigBean.driverClassName", "config.hikariConfigBean.connectionTestQuery", "config.hikariConfigBean.useCredentials", "config.hikariConfigBean.username", "config.hikariConfigBean.password", "config.batchCommit", "config.adlsGen2Connection.secureConnection", "config.adlsGen2Connection.storageContainer"})
@ConfigGroups(DatabricksGroups.class)
@PipelineLifecycleStage
public class DatabricksQueryDExecutor extends JdbcQueryDExecutor {
   @ConfigDefBean
   public DatabricksQueryExecutorConfig config;

   protected JdbcQueryExecutorConfig getQueryExecutorConfigBean() {
      return this.config;
   }
}
