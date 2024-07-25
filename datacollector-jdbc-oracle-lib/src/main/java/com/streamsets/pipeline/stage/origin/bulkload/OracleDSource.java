package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@GenerateResourceBundle
@StageDef(
   version = 3,
   label = "Oracle Bulkload",
   description = "Reads data from multiple Oracle tables",
   upgraderDef = "upgrader/OracleBulkload.yaml",
   icon = "oracle.png",
   onlineHelpRefUrl = "index.html?contextID=concept_lnz_kzp_zgb",
   resetOffset = true,
   producesEvents = true,
   tags = {"Oracle", "BULK", "BULKLOAD"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"hikariConfigBean.autoCommit", "hikariConfigBean.readOnly", "hikariConfigBean.transactionIsolation", "hikariConfigBean.driverClassName", "hikariConfigBean.connectionTestQuery", "hikariConfigBean.initialQuery"})
public class OracleDSource extends DPushSource {
   @ConfigDefBean
   public OracleSourceConfigBean oracleSourceConfigBean;
   @ConfigDefBean
   public OracleBulkHikariPoolConfigBean hikariConfigBean;

   protected PushSource createPushSource() {
      return new OracleSource(this.oracleSourceConfigBean, this.hikariConfigBean);
   }
}
