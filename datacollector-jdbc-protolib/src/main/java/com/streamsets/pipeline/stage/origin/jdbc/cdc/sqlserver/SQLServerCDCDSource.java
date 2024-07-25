package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.jdbc.SQLServerHikariPoolConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.events.OffsetRemovedEvent;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;

@StageDef(
   version = 10,
   label = "SQL Server CDC Client",
   description = "Origin that can read change events from an MS SQL Server Database",
   icon = "sql-server-multithreaded.png",
   resetOffset = true,
   producesEvents = true,
   eventDefs = {OffsetRemovedEvent.class},
   recordsByRef = true,
   upgrader = SQLServerCDCSourceUpgrader.class,
   upgraderDef = "upgrader/SQLServerCDCDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_nsg_fxc_v1b",
   tags = {"SQL", "SQL Server", "Microsoft", "CDC"}
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class SQLServerCDCDSource extends DPushSource {
   @ConfigDefBean
   public SQLServerHikariPoolConfigBean hikariConfigBean = new SQLServerHikariPoolConfigBean();
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean = new CommonSourceConfigBean();
   @ConfigDefBean
   public CDCTableJdbcConfigBean cdcTableJdbcConfigBean = new CDCTableJdbcConfigBean();

   protected PushSource createPushSource() {
      return new SQLServerCDCSource(this.hikariConfigBean, this.commonSourceConfigBean, this.cdcTableJdbcConfigBean, this.convertToTableJdbcConfigBean(this.cdcTableJdbcConfigBean));
   }

   private TableJdbcConfigBean convertToTableJdbcConfigBean(CDCTableJdbcConfigBean cdcTableJdbcConfigBean) {
      TableJdbcConfigBean tableJdbcConfigBean = new TableJdbcConfigBean();
      tableJdbcConfigBean.batchTableStrategy = cdcTableJdbcConfigBean.batchTableStrategy;
      tableJdbcConfigBean.quoteChar = QuoteChar.NONE;
      tableJdbcConfigBean.timeZoneID = "UTC";
      tableJdbcConfigBean.numberOfThreads = cdcTableJdbcConfigBean.numberOfThreads;
      tableJdbcConfigBean.tableOrderStrategy = cdcTableJdbcConfigBean.tableOrderStrategy;
      tableJdbcConfigBean.unknownTypeAction = cdcTableJdbcConfigBean.unknownTypeAction;
      return tableJdbcConfigBean;
   }
}
