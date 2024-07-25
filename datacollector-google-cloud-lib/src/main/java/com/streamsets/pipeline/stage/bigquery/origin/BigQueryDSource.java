package com.streamsets.pipeline.stage.bigquery.origin;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.stage.bigquery.lib.Groups;

@StageDef(
   version = 3,
   label = "Google BigQuery",
   description = "Executes a query job and processes the result from Google BigQuery",
   icon = "bigquery.png",
   execution = {ExecutionMode.STANDALONE},
   producesEvents = true,
   recordsByRef = true,
   eventDefs = {BigQuerySuccessEvent.class},
   upgrader = BigQuerySourceUpgrader.class,
   upgraderDef = "upgrader/BigQueryDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_n5w_ykv_q1b",
   tags = {"GCP", "Google", "BigQuery", "Cloud", "Platform"}
)
@ConfigGroups(Groups.class)
public class BigQueryDSource extends DSource {
   @ConfigDefBean
   public BigQuerySourceConfig conf = new BigQuerySourceConfig();

   protected Source createSource() {
      return new BigQuerySource(this.conf);
   }
}
