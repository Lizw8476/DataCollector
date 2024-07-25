package com.streamsets.pipeline.stage.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.jdbc.JdbcTargetConfigBean;
import com.streamsets.pipeline.lib.jdbc.RecordReaderWriterType;
import com.streamsets.pipeline.stage.config.OracleBrandedGroups;
import com.streamsets.pipeline.stage.config.OracleHikariPoolConfigBean;

@StageDef(
   version = 1,
   label = "Oracle (Preview)",
   description = "Write data to Oracle.",
   upgraderDef = "upgrader/OracleDTarget.yaml",
   icon = "oracle.png",
   onlineHelpRefUrl = "index.html?contextID=task_fbj_hjd_r1c"
)
@ConfigGroups(OracleBrandedGroups.class)
@HideConfigs({"hikariConfigBean.readOnly", "hikariConfigBean.autoCommit", "hikariConfigBean.driverClassName", "hikariConfigBean.connectionTestQuery", "jdbcTargetConfigBean.defaultOperation", "jdbcTargetConfigBean.encloseTableName", "jdbcTargetConfigBean.useMultiRowInsert"})
@GenerateResourceBundle
public class OracleDTarget extends DTarget {
   @ConfigDefBean
   public OracleHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcTargetConfigBean jdbcTargetConfigBean;

   protected OracleHikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Target createTarget() {
      return new OracleTarget(this.jdbcTargetConfigBean.schema, this.jdbcTargetConfigBean.tableNameTemplate, this.jdbcTargetConfigBean.columnNames, !this.hikariConfigBean.getDataConfig().isUpperCaseSchema(), this.jdbcTargetConfigBean.rollbackOnError, this.jdbcTargetConfigBean.useMultiRowInsert, this.jdbcTargetConfigBean.maxPrepStmtParameters, this.jdbcTargetConfigBean.changeLogFormat, this.hikariConfigBean.defaultOperation, this.jdbcTargetConfigBean.unsupportedAction, this.getHikariConfigBean(), this.jdbcTargetConfigBean.customDataSqlStateCodes, RecordReaderWriterType.ORACLE);
   }
}
