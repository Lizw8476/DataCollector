package com.streamsets.pipeline.stage.processor.kv.redis;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 2,
   label = "Redis Lookup Processor",
   description = "Performs key-value lookups in Redis.",
   icon = "redis.png",
   upgraderDef = "upgrader/RedisLookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_gpv_npr_pv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"conf.cache.retryOnCacheMiss"})
public class RedisLookupDProcessor extends DProcessor {
   @ConfigDefBean(
      groups = {"LOOKUP", "REDIS"}
   )
   public RedisLookupConfig conf;

   protected Processor createProcessor() {
      return new RedisLookupProcessor(this.conf);
   }
}
