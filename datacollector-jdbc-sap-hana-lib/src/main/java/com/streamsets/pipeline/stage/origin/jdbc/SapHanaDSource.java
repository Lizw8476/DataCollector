package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcSourceConfigBean;
import com.streamsets.pipeline.stage.config.SapHanaGroups;
import com.streamsets.pipeline.stage.config.SapHanaHikariPoolConfigBean;

@StageDef(
   version = 2,
   label = "SAP HANA Query Consumer",
   description = "Reads data from SAP HANA using a query",
   icon = "sapHanaIcon.png",
   execution = {ExecutionMode.STANDALONE},
   upgraderDef = "upgrader/SapHanaDSource.yaml",
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class, JDBCQuerySuccessEvent.class, JDBCQueryFailureEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_xkt_kww_gmb",
   tags = {"SAP", "HANA", "Query"}
)
@GenerateResourceBundle
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.queriesPerSecond", "commonSourceConfigBean.txnWindow", "hikariConfigBean.driverClassName", "hikariConfigBean.connectionTestQuery", "jdbcSourceConfigBean.txnIdColumnName", "jdbcSourceConfigBean.txnMaxSize"})
@ConfigGroups(SapHanaGroups.class)
public class SapHanaDSource extends JdbcDSource {
   @ConfigDefBean
   public SapHanaHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcSourceConfigBean jdbcSourceConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Source createSource() {
      return new SapHanaSource(this.jdbcSourceConfigBean.isIncrementalMode, this.jdbcSourceConfigBean.query, this.jdbcSourceConfigBean.initialOffset, this.jdbcSourceConfigBean.offsetColumn, this.jdbcSourceConfigBean.disableValidation, 0, this.jdbcSourceConfigBean.jdbcRecordType, this.commonSourceConfigBean, this.jdbcSourceConfigBean.createJDBCNsHeaders, this.jdbcSourceConfigBean.jdbcNsHeaderPrefix, (SapHanaHikariPoolConfigBean)this.getHikariConfigBean(), this.jdbcSourceConfigBean.unknownTypeAction, this.jdbcSourceConfigBean.queryInterval);
   }
}
