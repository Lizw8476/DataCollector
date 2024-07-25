package com.streamsets.pipeline.stage.origin.redis;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;

@StageDef(
   version = 7,
   label = "Redis Consumer",
   description = "Reads data from Redis",
   icon = "redis.png",
   upgrader = RedisSourceUpgrader.class,
   upgraderDef = "upgrader/RedisDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_dtz_npv_jw",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true
)
@ConfigGroups(Groups.class)
@HideConfigs({"redisOriginConfigBean.dataFormatConfig.compression", "redisOriginConfigBean.dataFormatConfig.compressionLibrary"})
@GenerateResourceBundle
public class RedisDSource extends DSource {
   @ConfigDefBean
   public RedisOriginConfigBean redisOriginConfigBean;

   protected Source createSource() {
      return new RedisSubscriptionSource(this.redisOriginConfigBean);
   }
}
