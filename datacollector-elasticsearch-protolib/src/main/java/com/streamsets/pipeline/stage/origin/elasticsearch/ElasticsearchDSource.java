package com.streamsets.pipeline.stage.origin.elasticsearch;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.stage.config.elasticsearch.ElasticsearchSourceConfig;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnectionGroups;

@GenerateResourceBundle
@StageDef(
   version = 3,
   label = "Elasticsearch",
   description = "Read data from an Elasticsearch cluster",
   icon = "elasticsearch_multithreaded.png",
   recordsByRef = true,
   resetOffset = true,
   upgraderDef = "upgrader/ElasticsearchDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pmh_xpm_2z",
   tags = {"Elasticsearch"}
)
@ConfigGroups(ElasticsearchConnectionGroups.class)
public class ElasticsearchDSource extends DPushSource {
   @ConfigDefBean
   public ElasticsearchSourceConfig conf;

   protected PushSource createPushSource() {
      return new ElasticsearchSource(this.conf);
   }
}
