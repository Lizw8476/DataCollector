package com.streamsets.pipeline.stage.processor.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBGroups;

@StageDef(
   version = 1,
   label = "MongoDB Atlas Lookup",
   description = "Performs KV lookups to enrich records",
   icon = "mongodb-atlas.png",
   upgraderDef = "upgrader/MongoDBAtlasDProcessor.yaml",
   onlineHelpRefUrl = ""
)
@ConfigGroups(MongoDBGroups.class)
@GenerateResourceBundle
@HideConfigs({"configBean.writeConcern", "configBean.cacheConfig.retryOnCacheMiss"})
public class MongoDBAtlasDProcessor extends DProcessor {
   @ConfigDefBean
   public MongoDBAtlasProcessorConfigBean configBean;

   protected Processor createProcessor() {
      return new MongoDBAtlasProcessor(this.configBean);
   }
}
