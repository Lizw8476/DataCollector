package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 1,
   label = "Google BigQuery",
   description = "Executes SQL statements against a BigQuery database",
   upgraderDef = "upgrader/enterprise/BigQueryDExecutor.yaml",
   icon = "bigquery.png",
   producesEvents = true,
   eventDefs = {SuccessfulQueryEvent.class, FailedQueryEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_pqv_nrb_btb",
   tags = {"GCP", "Google", "Cloud", "Platform", "BigQuery"}
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@PipelineLifecycleStage
public class BigQueryDExecutor extends DExecutor {
   @ConfigDefBean
   public BigQueryExecutorConfig conf;

   protected Executor createExecutor() {
      return new BigQueryExecutor(this.conf);
   }
}
