package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;
import com.streamsets.pipeline.lib.jdbc.PostgresEncryption;

@StageDef(
   version = 10,
   label = "PostgreSQL CDC Client",
   description = "Origin that reads change events from a PostgreSQL database",
   icon = "rdbms.png",
   recordsByRef = true,
   resetOffset = true,
   onlineHelpRefUrl = "index.html?contextID=task_v21_nm4_n2b",
   upgrader = PostgresCDCSourceUpgrader.class,
   upgraderDef = "upgrader/PostgresCDCSource.yaml",
   tags = {"PostgreSQL", "Postgres", "CDC"}
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@HideConfigs({"hikariConfigBean.autoCommit", "postgresCDCConfigBean.baseConfigBean.caseSensitive", "postgresCDCConfigBean.baseConfigBean.changeTypes", "postgresCDCConfigBean.baseConfigBean.queryTimeout", "postgresCDCConfigBean.parseQuery", "postgresCDCConfigBean.decoderValue", "postgresCDCConfigBean.minVersion", "postgresCDCConfigBean.replicationType"})
public class PostgresCDCDSource extends DSourceOffsetCommitter {
   @ConfigDefBean(
      groups = {"JDBC", "CREDENTIALS", "ENCRYPTION"}
   )
   public PostgresEncryption hikariConfigBean = new PostgresEncryption();
   @ConfigDefBean
   public PostgresCDCConfigBean postgresCDCConfigBean = new PostgresCDCConfigBean();

   protected Source createSource() {
      return new PostgresCDCSource(this.hikariConfigBean, this.postgresCDCConfigBean);
   }
}
