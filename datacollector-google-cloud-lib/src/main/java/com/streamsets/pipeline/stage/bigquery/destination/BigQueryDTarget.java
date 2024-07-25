package com.streamsets.pipeline.stage.bigquery.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.bigquery.lib.Groups;

@StageDef(
   version = 3,
   label = "Google BigQuery (Legacy)",
   description = "Streams data into Google Big Query",
   icon = "bigquery.png",
   producesEvents = false,
   beta = true,
   upgrader = BigQueryTargetUpgrader.class,
   upgraderDef = "upgrader/BigQueryDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_gxn_dsk_dbb"
)
@ConfigGroups(Groups.class)
public class BigQueryDTarget extends DTarget {
   @ConfigDefBean
   public BigQueryTargetConfig conf;

   protected Target createTarget() {
      return new BigQueryTarget(this.conf);
   }
}
