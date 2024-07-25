package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.jdbc.OracleHikariPoolConfigBean;

@StageDef(
   version = 22,
   label = "Oracle CDC Client",
   description = "Origin that can read change events from an Oracle Database",
   icon = "rdbms.png",
   recordsByRef = true,
   producesEvents = true,
   resetOffset = true,
   onlineHelpRefUrl = "index.html?contextID=task_ehh_mjj_tw",
   upgrader = OracleCDCSourceUpgrader.class,
   upgraderDef = "upgrader/OracleCDCDSource.yaml",
   tags = {"Oracle", "CDC"}
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@HideConfigs({"hikariConfigBean.autoCommit"})
public class OracleCDCDSource extends DSource {
   @ConfigDefBean(
      groups = {"JDBC", "CREDENTIALS"}
   )
   public OracleHikariPoolConfigBean hikariConfigBean = new OracleHikariPoolConfigBean();
   @ConfigDefBean
   public OracleCDCConfigBean oracleCDCConfigBean = new OracleCDCConfigBean();

   protected Source createSource() {
      return new OracleCDCSource(this.hikariConfigBean, this.oracleCDCConfigBean);
   }
}
