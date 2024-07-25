package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcSourceConfigBean;

@StageDef(
   version = 14,
   label = "JDBC Query Consumer",
   description = "Reads data from a JDBC source using a query.",
   icon = "rdbms.png",
   execution = {ExecutionMode.STANDALONE},
   upgrader = JdbcSourceUpgrader.class,
   upgraderDef = "upgrader/JdbcDSource.yaml",
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class, JDBCQuerySuccessEvent.class, JDBCQueryFailureEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_ryz_tkr_bs",
   tags = {"JDBC", "SQL", "SQL Server", "MySQL", "MariaDB", "Oracle", "PostgreSQL", "Microsoft", "AWS", "Amazon", "Aurora", "Query"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.queriesPerSecond"})
public class JdbcDSource extends DSource {
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean;
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcSourceConfigBean jdbcSourceConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Source createSource() {
      return new JdbcSource(this.jdbcSourceConfigBean.isIncrementalMode, this.jdbcSourceConfigBean.query, this.jdbcSourceConfigBean.initialOffset, this.jdbcSourceConfigBean.offsetColumn, this.jdbcSourceConfigBean.disableValidation, this.jdbcSourceConfigBean.txnIdColumnName, this.jdbcSourceConfigBean.txnMaxSize, this.jdbcSourceConfigBean.jdbcRecordType, this.commonSourceConfigBean, this.jdbcSourceConfigBean.createJDBCNsHeaders, this.jdbcSourceConfigBean.jdbcNsHeaderPrefix, this.getHikariConfigBean(), this.jdbcSourceConfigBean.unknownTypeAction, this.jdbcSourceConfigBean.queryInterval);
   }
}
