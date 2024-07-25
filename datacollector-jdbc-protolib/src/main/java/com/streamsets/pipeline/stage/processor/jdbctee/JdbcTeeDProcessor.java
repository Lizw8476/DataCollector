package com.streamsets.pipeline.stage.processor.jdbctee;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcTeeProcessorConfigBean;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;

@StageDef(
   version = 5,
   label = "JDBC Tee",
   description = "Write records to JDBC and enrich records with generated columns",
   upgrader = JdbcTeeUpgrader.class,
   upgraderDef = "upgrader/JdbcTeeDProcessor.yaml",
   icon = "rdbms.png",
   onlineHelpRefUrl = "index.html?contextID=task_qpj_ncy_hw",
   tags = {"JDBC", "SQL", "SQL Server", "MySQL", "MariaDB", "Oracle", "PostgreSQL", "Microsoft", "AWS", "Amazon", "Aurora"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"hikariConfigBean.readOnly", "hikariConfigBean.autoCommit"})
public class JdbcTeeDProcessor extends DProcessor {
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcTeeProcessorConfigBean jdbcTeeProcessorConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Processor createProcessor() {
      return new JdbcTeeProcessor(this.jdbcTeeProcessorConfigBean.schema, this.jdbcTeeProcessorConfigBean.tableNameTemplate, this.jdbcTeeProcessorConfigBean.customMappings, this.jdbcTeeProcessorConfigBean.generatedColumnMappings, this.jdbcTeeProcessorConfigBean.encloseTableName, this.jdbcTeeProcessorConfigBean.rollbackOnError, this.jdbcTeeProcessorConfigBean.useMultiRowOp, this.jdbcTeeProcessorConfigBean.maxPrepStmtParameters, this.jdbcTeeProcessorConfigBean.changeLogFormat, this.getHikariConfigBean(), this.jdbcTeeProcessorConfigBean.defaultOperation, this.jdbcTeeProcessorConfigBean.unsupportedAction);
   }
}
