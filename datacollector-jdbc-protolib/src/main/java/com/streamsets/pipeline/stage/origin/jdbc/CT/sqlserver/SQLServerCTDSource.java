package com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.jdbc.SQLServerHikariPoolConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;

@StageDef(
   version = 4,
   label = "SQL Server Change Tracking Client",
   description = "Origin that can read change events from an SQL Server Database",
   icon = "sql-server-multithreaded.png",
   resetOffset = true,
   producesEvents = true,
   recordsByRef = true,
   upgrader = SQLServerCTSourceUpgrader.class,
   upgraderDef = "upgrader/SQLServerCTDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_vsh_22s_r1b",
   tags = {"SQL", "SQL Server", "Microsoft", "CDC"}
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.txnWindow"})
public class SQLServerCTDSource extends DPushSource {
   @ConfigDefBean
   public SQLServerHikariPoolConfigBean hikariConfigBean = new SQLServerHikariPoolConfigBean();
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean = new CommonSourceConfigBean();
   @ConfigDefBean
   public CTTableJdbcConfigBean ctTableJdbcConfigBean = new CTTableJdbcConfigBean();

   protected PushSource createPushSource() {
      return new SQLServerCTSource(this.hikariConfigBean, this.commonSourceConfigBean, this.ctTableJdbcConfigBean, this.convertToTableJdbcConfigBean(this.ctTableJdbcConfigBean));
   }

   private TableJdbcConfigBean convertToTableJdbcConfigBean(CTTableJdbcConfigBean ctTableJdbcConfigBean) {
      TableJdbcConfigBean tableJdbcConfigBean = new TableJdbcConfigBean();
      tableJdbcConfigBean.batchTableStrategy = ctTableJdbcConfigBean.batchTableStrategy;
      tableJdbcConfigBean.timeZoneID = ctTableJdbcConfigBean.timeZoneID;
      tableJdbcConfigBean.quoteChar = QuoteChar.NONE;
      tableJdbcConfigBean.unknownTypeAction = ctTableJdbcConfigBean.unknownTypeAction;
      tableJdbcConfigBean.numberOfThreads = ctTableJdbcConfigBean.numberOfThreads;
      tableJdbcConfigBean.tableOrderStrategy = ctTableJdbcConfigBean.tableOrderStrategy;
      return tableJdbcConfigBean;
   }
}
