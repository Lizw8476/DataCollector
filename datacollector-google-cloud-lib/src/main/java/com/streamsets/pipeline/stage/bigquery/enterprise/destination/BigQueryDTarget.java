package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 6,
   label = "Google BigQuery",
   description = "Writes data to BigQuery",
   upgraderDef = "upgrader/enterprise/BigQueryDTarget.yaml",
   icon = "bigquery.png",
   onlineHelpRefUrl = "index.html?contextID=task_hhy_mxw_5qb"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class BigQueryDTarget extends DTarget {
   private static final Logger LOG = LoggerFactory.getLogger(BigQueryDTarget.class);
   @ConfigDefBean
   public BigQueryConfigBean config;

   protected Target createTarget() {
      return new BigQueryTarget(this.config);
   }
}
