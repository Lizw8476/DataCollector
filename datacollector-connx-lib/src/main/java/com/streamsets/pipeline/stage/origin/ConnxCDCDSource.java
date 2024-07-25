package com.streamsets.pipeline.stage.origin;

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
import com.streamsets.pipeline.stage.config.CONNXCDCDeleteEvent;
import com.streamsets.pipeline.stage.config.CONNXCDCInsertEvent;
import com.streamsets.pipeline.stage.config.CONNXCDCUpdateEvent;
import com.streamsets.pipeline.stage.config.CONNXFinalizeEvent;
import com.streamsets.pipeline.stage.config.CONNXSavePointEvent;
import com.streamsets.pipeline.stage.config.ConnxCDCSourceConfigBean;
import com.streamsets.pipeline.stage.config.ConnxGroups;
import com.streamsets.pipeline.stage.config.ConnxHikariPoolConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.JDBCQueryFailureEvent;
import com.streamsets.pipeline.stage.origin.jdbc.JdbcSourceUpgrader;

@StageDef(
   version = 2,
   label = "CONNX CDC",
   description = "Reads change data from CONNX Server.",
   icon = "connx_mainframe.png",
   execution = {ExecutionMode.STANDALONE},
   upgrader = JdbcSourceUpgrader.class,
   upgraderDef = "upgrader/ConnxCDCDSource.yaml",
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class, CONNXSavePointEvent.class, CONNXFinalizeEvent.class, CONNXCDCDeleteEvent.class, CONNXCDCUpdateEvent.class, CONNXCDCInsertEvent.class, JDBCQueryFailureEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_qxw_r4b_dwb",
   tags = {"CONNX", "SAG", "SoftwareAG", "CDC"}
)
@ConfigGroups(ConnxGroups.class)
@GenerateResourceBundle
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.queriesPerSecond", "commonSourceConfigBean.newTableQueryInterval", "commonSourceConfigBean.txnWindow", "commonSourceConfigBean.noMoreDataEventDelay", "hikariConfigBean.driverClassName", "hikariConfigBean.connectionTestQuery"})
public class ConnxCDCDSource extends DPushSource {
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean;
   @ConfigDefBean
   public ConnxHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public ConnxCDCSourceConfigBean connxCDCSourceConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected PushSource createPushSource() {
      return new ConnxCDCSource(this.connxCDCSourceConfigBean, this.commonSourceConfigBean, this.getHikariConfigBean());
   }
}
