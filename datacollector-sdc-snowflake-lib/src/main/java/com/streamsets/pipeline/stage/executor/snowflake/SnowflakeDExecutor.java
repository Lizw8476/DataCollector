package com.streamsets.pipeline.stage.executor.snowflake;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.stage.executor.jdbc.JdbcQueryDExecutor;

@StageDef(
   version = 6,
   label = "Snowflake",
   description = "Execute SQL queries in Snowflake",
   icon = "snowflake.png",
   upgraderDef = "upgrader/SnowflakeDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ftt_2rn_4qb",
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class},
   tags = {"Snowflake"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"config.hikariConfigBean.readOnly", "config.hikariConfigBean.autoCommit", "config.hikariConfigBean.driverClassName", "config.hikariConfigBean.driverProperties", "config.hikariConfigBean.maximumPoolSize", "config.hikariConfigBean.minIdle", "config.hikariConfigBean.connectionTimeout", "config.hikariConfigBean.idleTimeout", "config.hikariConfigBean.maxLifetime", "config.hikariConfigBean.transactionIsolation", "config.hikariConfigBean.initialQuery", "config.hikariConfigBean.connectionTestQuery", "config.hikariConfigBean.connection.connectionString", "config.hikariConfigBean.connection.useCredentials", "config.hikariConfigBean.connection.username", "config.hikariConfigBean.connection.password", "config.hikariConfigBean.connectionSelection", "config.batchCommit", "config.isParallel"})
@PipelineLifecycleStage
public class SnowflakeDExecutor extends JdbcQueryDExecutor {
   @ConfigDefBean
   public SnowflakeExecutorConfigBean config;

   protected SnowflakeExecutorConfigBean getQueryExecutorConfigBean() {
      return this.config;
   }
}
