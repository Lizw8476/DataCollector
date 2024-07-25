package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.multithread.SchemaFinishedEvent;
import com.streamsets.pipeline.lib.jdbc.multithread.TableFinishedEvent;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;

@StageDef(
   version = 13,
   label = "JDBC Multitable Consumer",
   description = "Reads data from a JDBC source using table names.",
   icon = "rdbms_multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class, SchemaFinishedEvent.class, TableFinishedEvent.class},
   upgrader = TableJdbcSourceUpgrader.class,
   upgraderDef = "upgrader/TableJdbcDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kst_m4w_4y",
   tags = {"JDBC", "SQL", "SQL Server", "MySQL", "MariaDB", "Oracle", "PostgreSQL", "Microsoft", "AWS", "Amazon", "Aurora"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.txnWindow"})
public class TableJdbcDSource extends DPushSource {
   @ConfigDefBean
   public TableJdbcConfigBean tableJdbcConfigBean;
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean;
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected TableJdbcConfigBean getTableJdbcConfigBean() {
      return this.tableJdbcConfigBean;
   }

   protected PushSource createPushSource() {
      return new TableJdbcSource(this.getHikariConfigBean(), this.commonSourceConfigBean, this.getTableJdbcConfigBean());
   }
}
