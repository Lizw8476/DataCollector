package com.streamsets.pipeline.stage.origin;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;
import com.streamsets.pipeline.lib.jdbc.PostgresEncryption;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.Groups;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresCDCConfigBean;

@StageDef(
   version = 5,
   label = "Aurora PostgreSQL CDC Client",
   description = "Processes Write-Ahead Logging (WAL) data to generate change data capture records for an Amazon Aurora PostgreSQL database",
   icon = "rdbms.png",
   recordsByRef = true,
   resetOffset = true,
   onlineHelpRefUrl = "index.html?contextID=task_ilc_x3k_lsb",
   upgraderDef = "upgrader/AuroraPostgresCDCSource.yaml",
   tags = {"AWS", "Amazon", "Aurora", "PostgreSQL", "Postgres", "CDC"}
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@HideConfigs({"hikariConfigBean.autoCommit", "auroraPostgresCDCConfigBean.baseConfigBean.caseSensitive", "auroraPostgresCDCConfigBean.baseConfigBean.changeTypes", "auroraPostgresCDCConfigBean.baseConfigBean.queryTimeout", "auroraPostgresCDCConfigBean.parseQuery", "auroraPostgresCDCConfigBean.decoderValue", "auroraPostgresCDCConfigBean.minVersion", "auroraPostgresCDCConfigBean.replicationType"})
public class AuroraPostgresCDCDSource extends DSourceOffsetCommitter {
   @ConfigDefBean(
      groups = {"JDBC", "CREDENTIALS", "ENCRYPTION"}
   )
   public PostgresEncryption hikariConfigBean = new PostgresEncryption();
   @ConfigDefBean
   public PostgresCDCConfigBean auroraPostgresCDCConfigBean = new PostgresCDCConfigBean();

   protected Source createSource() {
      return new AuroraPostgresCDCSource(this.hikariConfigBean, this.auroraPostgresCDCConfigBean);
   }
}
