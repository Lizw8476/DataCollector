package com.streamsets.pipeline.stage.origin;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.jdbc.JdbcSourceConfigBean;
import com.streamsets.pipeline.stage.config.ConnxGroups;
import com.streamsets.pipeline.stage.config.ConnxHikariPoolConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.JDBCQueryFailureEvent;
import com.streamsets.pipeline.stage.origin.jdbc.JDBCQuerySuccessEvent;
import com.streamsets.pipeline.stage.origin.jdbc.JdbcRecordType;
import com.streamsets.pipeline.stage.origin.jdbc.JdbcSource;

@StageDef(
   version = 1,
   label = "CONNX",
   description = "Reads data from CONNX Server.",
   icon = "connx_mainframe.png",
   execution = {ExecutionMode.STANDALONE},
   upgraderDef = "upgrader/ConnxDSource.yaml",
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class, JDBCQuerySuccessEvent.class, JDBCQueryFailureEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_xl2_q4b_dwb",
   tags = {"CONNX", "SAG", "SoftwareAG"}
)
@ConfigGroups(ConnxGroups.class)
@GenerateResourceBundle
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.queriesPerSecond", "commonSourceConfigBean.txnWindow", "jdbcSourceConfigBean.jdbcRecordType", "jdbcSourceConfigBean.txnIdColumnName", "jdbcSourceConfigBean.txnMaxSize", "hikariConfigBean.driverClassName", "hikariConfigBean.connectionTestQuery"})
public class ConnxDSource extends DSource {
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean;
   @ConfigDefBean
   public ConnxHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcSourceConfigBean jdbcSourceConfigBean;

   protected ConnxHikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Source createSource() {
      return new JdbcSource(this.jdbcSourceConfigBean.isIncrementalMode, this.jdbcSourceConfigBean.query, this.jdbcSourceConfigBean.initialOffset, this.jdbcSourceConfigBean.offsetColumn, this.jdbcSourceConfigBean.disableValidation, "", 0, JdbcRecordType.LIST_MAP, this.commonSourceConfigBean, this.jdbcSourceConfigBean.createJDBCNsHeaders, this.jdbcSourceConfigBean.jdbcNsHeaderPrefix, this.getHikariConfigBean(), this.jdbcSourceConfigBean.unknownTypeAction, this.jdbcSourceConfigBean.queryInterval);
   }
}
