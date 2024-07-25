package com.streamsets.pipeline.stage.executor.jdbc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 5,
   label = "JDBC Query",
   description = "Executes queries against JDBC compliant database",
   upgrader = JdbcQueryExecutorUpgrader.class,
   upgraderDef = "upgrader/JdbcQueryDExecutor.yaml",
   icon = "rdbms-executor.png",
   producesEvents = true,
   onlineHelpRefUrl = "index.html?contextID=task_ym2_3cv_sx",
   tags = {"JDBC", "SQL", "SQL Server", "MySQL", "MariaDB", "Oracle", "PostgreSQL", "Microsoft", "AWS", "Amazon", "Aurora"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"config.hikariConfigBean.readOnly"})
@PipelineLifecycleStage
public class JdbcQueryDExecutor extends DExecutor {
   @ConfigDefBean
   public JdbcQueryExecutorConfig config;

   protected JdbcQueryExecutorConfig getQueryExecutorConfigBean() {
      return this.config;
   }

   protected Executor createExecutor() {
      this.config.getHikariConfigBean().readOnly = false;
      return new JdbcQueryExecutor(this.getQueryExecutorConfigBean());
   }
}
