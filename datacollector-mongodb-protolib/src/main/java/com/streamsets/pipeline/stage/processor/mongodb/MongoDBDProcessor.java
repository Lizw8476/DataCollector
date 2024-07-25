package com.streamsets.pipeline.stage.processor.mongodb;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.common.mongodb.Groups;

@StageDef(
   version = 3,
   label = "MongoDB Lookup",
   description = "Performs KV lookups to enrich records",
   icon = "mongodb.png",
   upgraderDef = "upgrader/MongoDBDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_yt1_w4w_2fb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"configBean.cacheConfig.retryOnCacheMiss"})
public class MongoDBDProcessor extends DProcessor {
   @ConfigDefBean(
      groups = {"MONGODB", "LOOKUP", "CREDENTIALS", "ADVANCED"}
   )
   public MongoDBProcessorConfigBean configBean;

   protected Processor createProcessor() {
      return new MongoDBProcessor(this.configBean);
   }
}
