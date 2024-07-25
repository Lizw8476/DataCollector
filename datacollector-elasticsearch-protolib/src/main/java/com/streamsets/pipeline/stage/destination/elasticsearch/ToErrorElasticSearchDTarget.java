package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.HideStage.Type;

@StageDef(
   version = 12,
   label = "Write to Elasticsearch",
   description = "",
   icon = "",
   onlineHelpRefUrl = "index.html?contextID=task_uns_gtv_4r",
   upgrader = ElasticsearchDTargetUpgrader.class,
   upgraderDef = "upgrader/ToErrorElasticSearchDTarget.yaml"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"elasticSearchConfig.defaultOperation", "elasticSearchConfig.unsupportedAction"}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorElasticSearchDTarget extends ElasticSearchDTarget {
}
