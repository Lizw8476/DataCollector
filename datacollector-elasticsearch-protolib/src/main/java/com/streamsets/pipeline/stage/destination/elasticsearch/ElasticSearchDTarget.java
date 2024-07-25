package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.config.elasticsearch.ElasticsearchTargetConfig;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnectionGroups;

@GenerateResourceBundle
@StageDef(
   version = 12,
   label = "Elasticsearch",
   description = "Upload data to an Elasticsearch cluster",
   icon = "elasticsearch.png",
   onlineHelpRefUrl = "index.html?contextID=task_uns_gtv_4r",
   upgrader = ElasticsearchDTargetUpgrader.class,
   upgraderDef = "upgrader/ElasticSearchDTarget.yaml"
)
@ConfigGroups(ElasticsearchConnectionGroups.class)
public class ElasticSearchDTarget extends DTarget {
   @ConfigDefBean
   public ElasticsearchTargetConfig elasticSearchConfig;

   protected Target createTarget() {
      return new ElasticsearchTarget(this.elasticSearchConfig);
   }
}
