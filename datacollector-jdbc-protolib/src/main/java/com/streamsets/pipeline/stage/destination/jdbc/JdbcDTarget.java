package com.streamsets.pipeline.stage.destination.jdbc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcTargetConfigBean;
import com.streamsets.pipeline.lib.jdbc.RecordReaderWriterType;

@GenerateResourceBundle
@StageDef(
   version = 12,
   label = "JDBC Producer",
   description = "Insert, update, and delete data to a JDBC destination.",
   upgrader = JdbcTargetUpgrader.class,
   upgraderDef = "upgrader/JdbcDTarget.yaml",
   icon = "rdbms.png",
   onlineHelpRefUrl = "index.html?contextID=task_cx3_lhh_htq",
   tags = {"JDBC", "SQL", "SQL Server", "MySQL", "MariaDB", "Oracle", "PostgreSQL", "Microsoft", "AWS", "Amazon", "Aurora"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"hikariConfigBean.readOnly", "hikariConfigBean.autoCommit"})
public class JdbcDTarget extends DTarget {
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcTargetConfigBean jdbcTargetConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Target createTarget() {
      return new JdbcTarget(this.getSchema(), this.jdbcTargetConfigBean.tableNameTemplate, this.jdbcTargetConfigBean.columnNames, this.jdbcTargetConfigBean.encloseTableName, this.jdbcTargetConfigBean.rollbackOnError, this.jdbcTargetConfigBean.useMultiRowInsert, this.jdbcTargetConfigBean.maxPrepStmtParameters, this.jdbcTargetConfigBean.changeLogFormat, this.jdbcTargetConfigBean.defaultOperation, this.jdbcTargetConfigBean.unsupportedAction, this.getHikariConfigBean(), this.jdbcTargetConfigBean.customDataSqlStateCodes, RecordReaderWriterType.JDBC);
   }

   public String getSchema() {
      return this.jdbcTargetConfigBean.schema;
   }
}
